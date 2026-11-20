import { HttpError } from "../lib/http";
import type { Call, Member } from "./call";

// The socket is tagged with the member's key, so a delivery finds it with
// getWebSockets(key). Tagged sockets survive the object's hibernation.
export function openLive(call: Call, member: Member): Response {
  if (call.request.headers.get("Upgrade") !== "websocket") {
    throw new HttpError(426, "this address speaks WebSocket only");
  }
  const { 0: client, 1: server } = new WebSocketPair();
  call.state.acceptWebSocket(server, [member.publicKey]);
  return new Response(null, { status: 101, webSocket: client });
}
