import { HttpError, json } from "../lib/http";
import { KEY_PACKAGES_MAX_STORED, KEY_PACKAGE_MAX_CHARS } from "../lib/limits";
import { base64urlValue, parseObject } from "../lib/validate";
import { holdsDeliveryToken, signedMember } from "./auth";
import type { Call, Member } from "./call";
import { roleOf } from "./members";

export function uploadKeyPackages(call: Call, member: Member): Response {
  const list = parseObject(call.body).keyPackages;
  if (!Array.isArray(list) || list.length === 0 || list.length > KEY_PACKAGES_MAX_STORED) {
    throw new HttpError(400, `keyPackages must be a list of 1 to ${KEY_PACKAGES_MAX_STORED} items`);
  }
  const packages = list.map((item) => base64urlValue(item, "keyPackages item", KEY_PACKAGE_MAX_CHARS));
  const stored = call.sql.exec<{ total: number }>("SELECT count(*) AS total FROM key_packages WHERE owner = ?", member.publicKey).one().total;
  if (stored + packages.length > KEY_PACKAGES_MAX_STORED) {
    throw new HttpError(409, `at most ${KEY_PACKAGES_MAX_STORED} key packages can be stored`);
  }
  for (const data of packages) {
    call.sql.exec("INSERT INTO key_packages (owner, data) VALUES (?, ?)", member.publicKey, data);
  }
  return json({ stored: stored + packages.length }, 201);
}

// A member asks with a signature; a person in another community has no
// signature here and asks with the delivery token from the contact code.
export async function takeKeyPackage(call: Call): Promise<Response> {
  const owner = call.params.key;
  if (call.request.headers.has("Authorization")) {
    await signedMember(call);
    if (roleOf(call.sql, owner) === null) {
      throw new HttpError(404, "no such member");
    }
  } else if (!(await holdsDeliveryToken(call, owner))) {
    throw new HttpError(403, "sign the request as a member or send the delivery token");
  }
  const taken = call.sql
    .exec<{ data: string }>("DELETE FROM key_packages WHERE id = (SELECT min(id) FROM key_packages WHERE owner = ?) RETURNING data", owner)
    .toArray();
  if (taken.length === 0) {
    throw new HttpError(404, "no key package is left");
  }
  return json({ keyPackage: taken[0].data });
}
