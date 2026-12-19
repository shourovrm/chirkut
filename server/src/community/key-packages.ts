import { HttpError, json } from "../lib/http";
import { KEY_PACKAGES_MAX_STORED, KEY_PACKAGE_MAX_CHARS, KEY_PACKAGE_TAKES_PER_HOUR } from "../lib/limits";
import { base64urlValue, parseObject } from "../lib/validate";
import { holdsDeliveryToken, signedMember } from "./auth";
import type { Call, Guest, Member } from "./call";
import { roleOf } from "./members";

function parseOrdinaryPackages(body: Record<string, unknown>): string[] {
  if (!("keyPackages" in body)) {
    return [];
  }
  const list = body.keyPackages;
  if (!Array.isArray(list) || list.length === 0 || list.length > KEY_PACKAGES_MAX_STORED) {
    throw new HttpError(400, `keyPackages must be a list of 1 to ${KEY_PACKAGES_MAX_STORED} items`);
  }
  return list.map((item) => base64urlValue(item, "keyPackages item", KEY_PACKAGE_MAX_CHARS));
}

// A member sends ordinary packages, a last-resort package, or both.
export function uploadKeyPackages(call: Call, member: Member): Response {
  const body = parseObject(call.body);
  const packages = parseOrdinaryPackages(body);
  const lastResort = "lastResort" in body ? base64urlValue(body.lastResort, "lastResort", KEY_PACKAGE_MAX_CHARS) : null;
  if (packages.length === 0 && lastResort === null) {
    throw new HttpError(400, "send keyPackages, lastResort or both");
  }
  const stored = call.sql.exec<{ total: number }>("SELECT count(*) AS total FROM key_packages WHERE owner = ?", member.publicKey).one().total;
  if (stored + packages.length > KEY_PACKAGES_MAX_STORED) {
    throw new HttpError(409, `at most ${KEY_PACKAGES_MAX_STORED} key packages can be stored`);
  }
  for (const data of packages) {
    call.sql.exec("INSERT INTO key_packages (owner, data) VALUES (?, ?)", member.publicKey, data);
  }
  if (lastResort !== null) {
    call.sql.exec("INSERT OR REPLACE INTO last_resort_key_packages (owner, data) VALUES (?, ?)", member.publicKey, lastResort);
  }
  return json({ stored: stored + packages.length }, 201);
}

// Counts the take before it happens, so a refused one takes nothing.
function countTake(call: Call, owner: string, taker: string): void {
  const hour = Math.floor(Date.now() / 3_600_000);
  const { taken } = call.sql
    .exec<{ taken: number }>(
      `INSERT INTO key_package_takes (owner, taker, hour, taken) VALUES (?, ?, ?, 1)
       ON CONFLICT (owner, taker) DO UPDATE SET
         taken = CASE WHEN hour = excluded.hour THEN taken + 1 ELSE 1 END,
         hour = excluded.hour
       RETURNING taken`,
      owner,
      taker,
      hour,
    )
    .one();
  if (taken > KEY_PACKAGE_TAKES_PER_HOUR) {
    throw new HttpError(429, `at most ${KEY_PACKAGE_TAKES_PER_HOUR} key packages can be taken from one member in an hour`);
  }
}

// A member asks with a signature; a person in another community has no
// signature here and asks with the delivery token from the contact code.
// Whoever holds the token counts as one taker, called "token".
async function identifyTaker(call: Call, owner: string): Promise<string> {
  if (call.request.headers.has("Authorization")) {
    const member = await signedMember(call);
    if (roleOf(call.sql, owner) === null) {
      throw new HttpError(404, "no such member");
    }
    return member.publicKey;
  }
  if (!(await holdsDeliveryToken(call, owner))) {
    throw new HttpError(403, "sign the request as a member or send the delivery token");
  }
  return "token";
}

export async function takeKeyPackage(call: Call): Promise<Response> {
  const owner = call.params.key;
  countTake(call, owner, await identifyTaker(call, owner));
  return json({ keyPackage: takeOne(call.sql, owner) });
}

// A guest may take its member's packages, and nobody else's. It counts as one taker, like a member.
export function takeMemberKeyPackage(call: Call, guest: Guest): Response {
  countTake(call, guest.memberKey, guest.publicKey);
  return json({ keyPackage: takeOne(call.sql, guest.memberKey) });
}

function takeOne(sql: SqlStorage, owner: string): string {
  const taken = sql
    .exec<{ data: string }>("DELETE FROM key_packages WHERE id = (SELECT min(id) FROM key_packages WHERE owner = ?) RETURNING data", owner)
    .toArray();
  if (taken.length > 0) {
    return taken[0].data;
  }
  // The last-resort package is not deleted: nobody is left unreachable.
  const lastResort = sql.exec<{ data: string }>("SELECT data FROM last_resort_key_packages WHERE owner = ?", owner).toArray();
  if (lastResort.length === 0) {
    throw new HttpError(404, "no key package is left");
  }
  return lastResort[0].data;
}
