import { HttpError } from "../lib/http";
import { JSON_BODY_MAX_BYTES, FILE_MAX_BYTES, MESSAGE_REQUEST_MAX_BYTES } from "../lib/limits";
import type { Call, Member } from "./call";
import { downloadFile, uploadFile } from "./files";
import { createInvite, describeCommunity, join } from "./invites";
import { takeKeyPackage, uploadKeyPackages } from "./key-packages";
import { openLive } from "./live";
import { acknowledge, deliver, listMessages } from "./mailbox";
import { approveMember, listMembers, removeMember, setRole, updateMe } from "./members";
import { callServers } from "./turn";

const KEY = "(?<key>[\\w-]{43})";

type OpenHandler = (call: Call) => Response | Promise<Response>;
type MemberHandler = (call: Call, member: Member) => Response | Promise<Response>;

interface RouteBase {
  // Matched against the path after /c/{community}.
  path: RegExp;
  method: string;
  maxBody: number;
}

// An open route does its own check, if it needs one.
type Route = RouteBase &
  ({ who: "anyone"; handler: OpenHandler } | { who: "member" | "admin"; handler: MemberHandler });

function open(method: string, path: string, handler: OpenHandler, maxBody = JSON_BODY_MAX_BYTES): Route {
  return { method, path: new RegExp(`^${path}$`), who: "anyone", handler, maxBody };
}

function signed(method: string, path: string, who: "member" | "admin", handler: MemberHandler, maxBody = JSON_BODY_MAX_BYTES): Route {
  return { method, path: new RegExp(`^${path}$`), who, handler, maxBody };
}

export const routes: Route[] = [
  open("GET", "/", describeCommunity),
  signed("POST", "/invites", "admin", createInvite),
  open("POST", "/join", join),
  signed("GET", "/members", "member", listMembers),
  signed("POST", `/members/${KEY}/approve`, "admin", approveMember),
  signed("POST", `/members/${KEY}/remove`, "member", removeMember),
  signed("POST", `/members/${KEY}/role`, "admin", setRole),
  signed("PUT", "/me", "member", updateMe),
  signed("POST", "/key-packages", "member", uploadKeyPackages),
  open("POST", `/members/${KEY}/key-package`, takeKeyPackage),
  open("POST", `/mailboxes/${KEY}`, deliver, MESSAGE_REQUEST_MAX_BYTES),
  signed("GET", "/mailbox", "member", listMessages),
  signed("POST", "/mailbox/ack", "member", acknowledge),
  signed("GET", "/live", "member", openLive),
  signed("POST", "/files", "member", uploadFile, FILE_MAX_BYTES),
  open("GET", "/files/(?<id>[\\w-]{22})", downloadFile),
  signed("GET", "/turn", "member", (call) => callServers(call.env)),
];

export function findRoute(method: string, path: string): { route: Route; params: Record<string, string> } {
  const matching = routes.filter((candidate) => candidate.path.test(path));
  if (matching.length === 0) {
    throw new HttpError(404, "no such address");
  }
  const route = matching.find((candidate) => candidate.method === method);
  if (!route) {
    throw new HttpError(405, "method not allowed here");
  }
  return { route, params: route.path.exec(path)?.groups ?? {} };
}
