import { HttpError, readBody } from "../lib/http";
import { JSON_BODY_MAX_BYTES } from "../lib/limits";
import { setupLink } from "../setup/page";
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
const KEY_IN_LINK = /key=([\w-]{43})/;
const BARE_KEY = /^[\w-]{43}$/;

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
  return Promise.all(registered.map(async (entry) => ({ ...entry, summary: await env.COMMUNITY.getByName(entry.id).summary() })));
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

// The key is what the phones seal profiles with; the server never has it, so it is taken from
// an invite link an admin shared earlier.
function communityKey(text: string): string {
  const key = KEY_IN_LINK.exec(text)?.[1] ?? (BARE_KEY.test(text.trim()) ? text.trim() : null);
  if (key === null) {
    throw new HttpError(400, "Paste an old invite link of this community, or its community key of 43 characters.");
  }
  return key;
}

async function recover(request: Request, env: Env): Promise<Response> {
  const form = await formOf(request);
  const entry = await registeredCommunity(env, form);
  const key = communityKey(form.get("key") ?? "");
  const code = await env.COMMUNITY.getByName(entry.id).recoveryCode();
  const link = `${new URL(request.url).origin}/c/${entry.id}#invite=${code}&key=${key}`;
  return recoveryPage(entry.name, link);
}

async function reset(request: Request, env: Env): Promise<Response> {
  const form = await formOf(request);
  const entry = await registeredCommunity(env, form);
  if (form.get("name") !== entry.name) {
    throw new HttpError(400, "The name did not match, so nothing was deleted.");
  }
  await env.COMMUNITY.getByName(entry.id).reset();
  await env.SETUP.getByName("setup").forget(entry.id);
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
    case "/owner/reset":
      return reset(request, env);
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

// The owner's pages. Without OWNER_CODE they only say how to set it.
export async function handleOwner(request: Request, env: Env): Promise<Response> {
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
