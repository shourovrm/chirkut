import { HttpError, errorResponse, json, readBody } from "./lib/http";
import { JSON_BODY_MAX_BYTES, NAME_MAX_CHARS, PROFILE_MAX_CHARS } from "./lib/limits";
import { base64urlField, keyField, parseObject, textField } from "./lib/validate";
import { randomToken } from "./lib/bytes";
import { handleOwner } from "./owner/owner";
import { setupPage } from "./setup/page";

export { Community } from "./community/community";
export { Setup } from "./setup/setup";

const COMMUNITY_PATH = /^\/c\/[\w-]{22}(\/|$)/;

async function showSetupPage(request: Request, env: Env): Promise<Response> {
  const code = await env.SETUP.getByName("setup").code();
  return setupPage(new URL(request.url).origin, code);
}

async function createCommunity(request: Request, env: Env): Promise<Response> {
  const body = parseObject(await readBody(request, JSON_BODY_MAX_BYTES));
  const code = textField(body, "code", 64);
  const name = textField(body, "name", NAME_MAX_CHARS);
  const adminKey = keyField(body, "adminKey");
  const adminProfile = base64urlField(body, "profile", PROFILE_MAX_CHARS);

  if (!(await env.SETUP.getByName("setup").consume(code))) {
    throw new HttpError(403, "the setup code is wrong or already used");
  }
  const community = randomToken(16);
  await env.COMMUNITY.getByName(community).create({ name, adminKey, adminProfile });
  await env.SETUP.getByName("setup").register(community, name);
  return json({ community }, 201);
}

const PAGES: Record<string, (request: Request, env: Env) => Promise<Response>> = {
  "GET /": showSetupPage,
  "POST /setup": createCommunity,
};

async function route(request: Request, env: Env): Promise<Response> {
  const { pathname } = new URL(request.url);
  const page = PAGES[`${request.method} ${pathname}`];
  if (page) {
    return page(request, env);
  }
  if (pathname === "/owner" || pathname.startsWith("/owner/")) {
    return handleOwner(request, env);
  }
  if (COMMUNITY_PATH.test(pathname)) {
    return env.COMMUNITY.getByName(pathname.split("/")[2]).fetch(request);
  }
  if (pathname === "/" || pathname === "/setup") {
    throw new HttpError(405, "method not allowed here");
  }
  throw new HttpError(404, "no such address");
}

export default {
  async fetch(request, env): Promise<Response> {
    try {
      return await route(request, env);
    } catch (error) {
      if (error instanceof HttpError) {
        return errorResponse(error);
      }
      console.error("unhandled error", error instanceof Error ? error.name : "unknown");
      return errorResponse(new HttpError(500, "internal error"));
    }
  },
} satisfies ExportedHandler<Env>;
