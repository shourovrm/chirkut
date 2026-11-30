import { HttpError } from "../lib/http";
import type { Call, Member } from "./call";

// The phone sends "ping" every 10 seconds. A frozen or disconnected phone sends none, while
// its socket can look open for minutes.
const QUIET_AFTER_MS = 25_000;

// The socket is tagged with the member's key, so a delivery finds it with
// getWebSockets(key). Tagged sockets survive the object's hibernation.
export function openLive(call: Call, member: Member): Response {
  if (call.request.headers.get("Upgrade") !== "websocket") {
    throw new HttpError(426, "this address speaks WebSocket only");
  }
  const { 0: client, 1: server } = new WebSocketPair();
  call.state.acceptWebSocket(server, [member.publicKey]);
  // Kept with the socket through hibernation: until the first ping, this says it is fresh.
  server.serializeAttachment(Date.now());
  return new Response(null, { status: 101, webSocket: client });
}

// Whether the phone behind this socket was heard from lately, and so needs no wake-up.
export function isListening(state: DurableObjectState, socket: WebSocket): boolean {
  const openedAt = socket.deserializeAttachment() as number | null;
  const pingedAt = state.getWebSocketAutoResponseTimestamp(socket)?.getTime();
  return Date.now() - (pingedAt ?? openedAt ?? 0) < QUIET_AFTER_MS;
}
