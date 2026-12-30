import { HttpError, json, readBody } from "../lib/http";
import { JSON_BODY_MAX_BYTES } from "../lib/limits";
import { setupLink } from "../setup/page";
import { requireOwnerCode } from "./code";
import { COMMUNITIES_PATH, handleCommunities } from "./communities";
import {
  type CommunityRow,
  dashboardPage,
  messagePage,
  newCommunityPage,
  notConfiguredPage,
  recoveryPage,
  signInPage,
} from "./pages";

const COOKIE = "__Host-owner";
const COMMUNITY_ID = /^[\w-]{22}$/;
const SETUP_CODE_PATH = "/owner/setup-code";

async function formOf(request: Request): Promise<URLSearchParams> {
  return new URLSearchParams(new TextDecoder().decode(await readBody(request, JSON_BODY_MAX_BYTES)));
}

function sessionOf(request: Request): string {
  for (const part of (request.headers.get("Cookie") ?? "").split("; ")) {
    if (part.startsWith(`${COOKIE}=`)) {
      return part.slice(COOKIE.length + 1);
    }
  }
  return "";
}

function cookie(value: string, maxAgeSeconds: number): string {
  return `${COOKIE}=${value}; Path=/; HttpOnly; Secure; SameSite=Strict; Max-Age=${maxAgeSeconds}`;
}

function redirectToOwner(setCookie?: string): Response {
  const headers = new Headers({ Location: "/owner" });
  if (setCookie) {
    headers.set("Set-Cookie", setCookie);
  }
  return new Response(null, { status: 303, headers });
}

async function signIn(request: Request, env: Env): Promise<Response> {
  const setup = env.SETUP.getByName("setup");
  const address = request.headers.get("CF-Connecting-IP") ?? "unknown";
  const outcome = await setup.signIn(address, (await formOf(request)).get("code") ?? "");
  if (outcome === "limited") {
    throw new HttpError(429, "Too many wrong codes. Try again in a while.");
  }
  if (outcome === "wrong") {
    throw new HttpError(403, "That is not the owner code.");
  }
  return redirectToOwner(cookie(await setup.startSession(), 3600));
}

async function listCommunities(env: Env): Promise<CommunityRow[]> {
  const registered = await env.SETUP.getByName("setup").communities();
  return Promise.all(
    registered.map(async (entry) => {
      const community = env.COMMUNITY.getByName(entry.id);
      return {
        ...entry,
        summary: await community.summary(),
        backupRequest: await community.backupRequest(),
        deletesAt: await community.deletesAt(),
      };
    }),
  );
}

async function registeredCommunity(env: Env, form: URLSearchParams) {
  const id = form.get("community") ?? "";
  const found = (await env.SETUP.getByName("setup").communities()).find((entry) => entry.id === id);
  if (!COMMUNITY_ID.test(id) || !found) {
    throw new HttpError(404, "No such community.");
  }
  return found;
}

async function newCommunity(request: Request, env: Env): Promise<Response> {
  const code = await env.SETUP.getByName("setup").issueCode();
  return newCommunityPage(setupLink(new URL(request.url).origin, code));
}

// The community key is what the phones seal profiles with, and the server must never have it.
// The owner page splits the pasted link in the browser and keeps the key there, so a request
// that carries one is refused.
async function recover(request: Request, env: Env): Promise<Response> {
  const form = await formOf(request);
  if (form.has("key")) {
    throw new HttpError(400, "The community key must not be sent to the server. Use the form on the owner page.");
  }
  const entry = await registeredCommunity(env, form);
  const code = await env.COMMUNITY.getByName(entry.id).recoveryCode();
  return recoveryPage({ origin: new URL(request.url).origin, id: entry.id, name: entry.name, code });
}

// A plain yes or no to the backup home an admin asked for.
async function answerBackup(request: Request, env: Env): Promise<Response> {
  const form = await formOf(request);
  const entry = await registeredCommunity(env, form);
  await env.COMMUNITY.getByName(entry.id).answerBackup(form.get("answer") === "yes");
  return redirectToOwner();
}

async function keep(request: Request, env: Env): Promise<Response> {
  const entry = await registeredCommunity(env, await formOf(request));
  await env.COMMUNITY.getByName(entry.id).keep();
  return redirectToOwner();
}

async function reset(request: Request, env: Env): Promise<Response> {
  const form = await formOf(request);
  const entry = await registeredCommunity(env, form);
  if (form.get("name") !== entry.name) {
    throw new HttpError(400, "The name did not match, so nothing was deleted.");
  }
  await env.COMMUNITY.getByName(entry.id).requestDeletion({ id: entry.id, origin: new URL(request.url).origin });
  return redirectToOwner();
}

async function signedIn(request: Request, env: Env, method: string, pathname: string): Promise<Response> {
  if (pathname === "/owner" && method === "GET") {
    return dashboardPage(await listCommunities(env));
  }
  if (method !== "POST") {
    throw new HttpError(404, "No such page.");
  }
  switch (pathname) {
    case "/owner/new-community":
      return newCommunity(request, env);
    case "/owner/recover":
      return recover(request, env);
    case "/owner/backup":
      return answerBackup(request, env);
    case "/owner/reset":
      return reset(request, env);
    case "/owner/keep":
      return keep(request, env);
    case "/owner/sign-out":
      return redirectToOwner(cookie("", 0));
    default:
      throw new HttpError(404, "No such page.");
  }
}

async function dispatch(request: Request, env: Env): Promise<Response> {
  const { pathname } = new URL(request.url);
  if (pathname === "/owner/sign-in" && request.method === "POST") {
    return signIn(request, env);
  }
  if (!(await env.SETUP.getByName("setup").isSession(sessionOf(request)))) {
    if (pathname === "/owner" && request.method === "GET") {
      return signInPage();
    }
    throw new HttpError(401, "Sign in first.");
  }
  return signedIn(request, env, request.method, pathname);
}

// The app asks here for a one-time setup code.
async function issueSetupCode(request: Request, env: Env): Promise<Response> {
  if (request.method !== "POST") {
    throw new HttpError(405, "method not allowed here");
  }
  await requireOwnerCode(request, env);
  return json({ code: await env.SETUP.getByName("setup").issueCode() });
}

// The owner's pages. Without OWNER_CODE they only say how to set it.
export async function handleOwner(request: Request, env: Env): Promise<Response> {
  const { pathname } = new URL(request.url);
  if (pathname === SETUP_CODE_PATH) {
    return issueSetupCode(request, env);
  }
  if (pathname === COMMUNITIES_PATH || pathname.startsWith(`${COMMUNITIES_PATH}/`)) {
    return handleCommunities(request, env);
  }
  if (!env.OWNER_CODE) {
    return notConfiguredPage();
  }
  try {
    return await dispatch(request, env);
  } catch (error) {
    if (error instanceof HttpError) {
      return messagePage(error.status, error.message);
    }
    throw error;
  }
}
