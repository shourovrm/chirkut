import { HttpError, json, readBody } from "../lib/http";
import { JSON_BODY_MAX_BYTES } from "../lib/limits";
import { parseObject } from "../lib/validate";
import type { RegisteredCommunity } from "../setup/setup";
import { requireOwnerCode } from "./code";

export const COMMUNITIES_PATH = "/owner/communities";
const ONE_COMMUNITY = /^\/owner\/communities\/([\w-]{22})\/(delete|keep|backup)$/;

interface Action {
  request: Request;
  env: Env;
  entry: RegisteredCommunity;
}

async function listed(env: Env): Promise<Response> {
  const registered = await env.SETUP.getByName("setup").communities();
  const communities = await Promise.all(
    registered.map(async ({ id, name }) => {
      const community = env.COMMUNITY.getByName(id);
      const { members } = await community.summary();
      const deletesAt = (await community.deletesAt()) ?? undefined;
      const copyAskedBy = (await community.backupRequest())?.by;
      return { id, name, members, isCopy: await community.isCopy(), deletesAt, copyAskedBy };
    }),
  );
  return json({ communities });
}

async function sentFields(request: Request) {
  const body = await readBody(request, JSON_BODY_MAX_BYTES);
  return body.length === 0 ? {} : parseObject(body);
}

async function remove({ request, env, entry }: Action): Promise<Response> {
  const { by } = await sentFields(request);
  const outcome = await env.COMMUNITY.getByName(entry.id).requestDeletion({
    id: entry.id,
    origin: new URL(request.url).origin,
    by: typeof by === "string" ? by : undefined,
  });
  return json(outcome);
}

async function keep({ env, entry }: Action): Promise<Response> {
  await env.COMMUNITY.getByName(entry.id).keep();
  return json({ ok: true });
}

async function answerBackup({ request, env, entry }: Action): Promise<Response> {
  const { approve } = await sentFields(request);
  if (typeof approve !== "boolean") {
    throw new HttpError(400, "approve must be true or false");
  }
  const community = env.COMMUNITY.getByName(entry.id);
  // Asked first: an error thrown inside the object would arrive here without its status.
  if ((await community.backupRequest()) === null) {
    throw new HttpError(404, "no backup waits for an answer");
  }
  await community.answerBackup(approve);
  return json({ ok: true });
}

const ACTIONS: Record<string, (action: Action) => Promise<Response>> = { delete: remove, keep, backup: answerBackup };

// The same things the owner's page does, for the app. Errors are JSON, not pages.
export async function handleCommunities(request: Request, env: Env): Promise<Response> {
  await requireOwnerCode(request, env);
  const { pathname } = new URL(request.url);
  if (pathname === COMMUNITIES_PATH && request.method === "GET") {
    return listed(env);
  }
  const [, id, action] = ONE_COMMUNITY.exec(pathname) ?? [];
  const entry = (await env.SETUP.getByName("setup").communities()).find((community) => community.id === id);
  if (!entry || request.method !== "POST") {
    throw new HttpError(404, "no such community");
  }
  return ACTIONS[action]({ request, env, entry });
}
