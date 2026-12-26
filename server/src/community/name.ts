import { json } from "../lib/http";
import { NAME_MAX_CHARS } from "../lib/limits";
import { parseObject, textField } from "../lib/validate";
import type { Call, Member } from "./call";
import { requireFounder } from "./records";

export function communityName(sql: SqlStorage): string {
  return sql.exec<{ value: string }>("SELECT value FROM meta WHERE name = 'name'").one().value;
}

export async function renameCommunity(call: Call, member: Member): Promise<Response> {
  requireFounder(call.sql, member);
  const name = textField(parseObject(call.body), "name", NAME_MAX_CHARS);
  // The owner's page lists the communities by name, from a list of its own.
  const id = new URL(call.request.url).pathname.split("/")[2];
  await call.env.SETUP.getByName("setup").rename(id, name);
  call.sql.exec("UPDATE meta SET value = ? WHERE name = 'name'", name);
  return json({ ok: true });
}
