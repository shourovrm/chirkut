import { HttpError } from "../lib/http";
import { JSON_BODY_MAX_BYTES, FILE_MAX_BYTES, MESSAGE_REQUEST_MAX_BYTES } from "../lib/limits";
import type { Call, Guest, Member } from "./call";
import { downloadFile, uploadFile } from "./files";
import { createGuestPass, endGuestPass, listGuestPasses, redeemGuestPass } from "./guests";
import { createInvite, describeCommunity, join } from "./invites";
import { takeKeyPackage, takeMemberKeyPackage, uploadKeyPackages } from "./key-packages";
import { openLive } from "./live";
import { acknowledge, deliver, deliverFromGuest, listMessages } from "./mailbox";
import { MIRROR_MAX_BYTES, addRecord, backupStatus, mirror, requestBackup } from "./backup";
import { approveMember, listMembers, removeMember, setRole, updateMe } from "./members";
import { renameCommunity } from "./name";
import { callServers } from "./turn";

const KEY = "(?<key>[\\w-]{43})";

type OpenHandler = (call: Call) => Response | Promise<Response>;
type MemberHandler = (call: Call, member: Member) => Response | Promise<Response>;
type GuestHandler = (call: Call, guest: Guest) => Response | Promise<Response>;

interface RouteBase {
  // Matched against the path after /c/{community}.
  path: RegExp;
  method: string;
  maxBody: number;
}

// An open route does its own check, if it needs one.
type Route = RouteBase &
  ({ who: "anyone"; handler: OpenHandler } | { who: "member" | "admin"; handler: MemberHandler } | { who: "guest"; handler: GuestHandler });

function open(method: string, path: string, handler: OpenHandler, maxBody = JSON_BODY_MAX_BYTES): Route {
  return { method, path: new RegExp(`^${path}$`), who: "anyone", handler, maxBody };
}

interface SignedRoute {
  method: string;
  path: string;
  who: "member" | "admin";
  handler: MemberHandler;
  maxBody?: number;
}

function signed({ method, path, who, handler, maxBody = JSON_BODY_MAX_BYTES }: SignedRoute): Route {
  return { method, path: new RegExp(`^${path}$`), who, handler, maxBody };
}

function guestRoute(method: string, path: string, handler: GuestHandler, maxBody = JSON_BODY_MAX_BYTES): Route {
  return { method, path: new RegExp(`^${path}$`), who: "guest", handler, maxBody };
}

const routes: Route[] = [
  open("GET", "/", describeCommunity),
  signed({ method: "PUT", path: "/name", who: "admin", handler: renameCommunity }),
  signed({ method: "POST", path: "/invites", who: "admin", handler: createInvite }),
  open("POST", "/join", join),
  signed({ method: "GET", path: "/members", who: "member", handler: listMembers }),
  signed({ method: "POST", path: `/members/${KEY}/approve`, who: "admin", handler: approveMember }),
  signed({ method: "POST", path: `/members/${KEY}/remove`, who: "member", handler: removeMember }),
  signed({ method: "POST", path: `/members/${KEY}/role`, who: "admin", handler: setRole }),
  signed({ method: "POST", path: "/records", who: "admin", handler: addRecord }),
  signed({ method: "POST", path: "/backup-requests", who: "admin", handler: requestBackup }),
  signed({ method: "GET", path: "/backup", who: "member", handler: backupStatus }),
  signed({ method: "POST", path: "/mirror", who: "admin", handler: mirror, maxBody: MIRROR_MAX_BYTES }),
  signed({ method: "PUT", path: "/me", who: "member", handler: updateMe }),
  signed({ method: "POST", path: "/key-packages", who: "member", handler: uploadKeyPackages }),
  open("POST", `/members/${KEY}/key-package`, takeKeyPackage),
  open("POST", `/mailboxes/${KEY}`, deliver, MESSAGE_REQUEST_MAX_BYTES),
  signed({ method: "GET", path: "/mailbox", who: "member", handler: listMessages }),
  signed({ method: "POST", path: "/mailbox/ack", who: "member", handler: acknowledge }),
  signed({ method: "GET", path: "/live", who: "member", handler: openLive }),
  signed({ method: "POST", path: "/files", who: "member", handler: uploadFile, maxBody: FILE_MAX_BYTES }),
  open("GET", "/files/(?<id>[\\w-]{22})", downloadFile),
  signed({ method: "POST", path: "/guests", who: "member", handler: createGuestPass }),
  signed({ method: "GET", path: "/guests", who: "member", handler: listGuestPasses }),
  open("POST", "/guests/redeem", redeemGuestPass),
  signed({ method: "POST", path: `/guests/${KEY}/end`, who: "member", handler: endGuestPass }),
  guestRoute("GET", "/guest/mailbox", listMessages),
  guestRoute("POST", "/guest/mailbox/ack", acknowledge),
  guestRoute("POST", "/guest/messages", deliverFromGuest, MESSAGE_REQUEST_MAX_BYTES),
  guestRoute("POST", "/guest/key-package", takeMemberKeyPackage),
  signed({ method: "GET", path: "/turn", who: "member", handler: (call) => callServers(call.env) }),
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
