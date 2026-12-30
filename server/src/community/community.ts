import { DurableObject } from "cloudflare:workers";
import { HttpError, errorResponse, readBody } from "../lib/http";
import { requireAdmin, signedGuest, signedMember } from "./auth";
import { type BackupRequest, decideBackup, pendingBackup } from "./backup";
import type { Call } from "./call";
import { alarmBy, runCleanup } from "./cleanup";
import {
  type DeletionOutcome,
  type DeletionRequest,
  deleteCommunity,
  keepCommunity,
  plannedDeletion,
  requestDeletion,
} from "./deletion";
import { type CommunitySummary, DELETED_MARK, issueRecovery, summarize } from "./owner";
import { ORIGIN_ID } from "./records";
import { findRoute } from "./routes";
import { createTables } from "./schema";

const PATH_PREFIX = /^\/c\/[\w-]{22}/;

export interface NewCommunity {
  name: string;
  adminKey: string;
  adminProfile: string;
}

export class Community extends DurableObject<Env> {
  constructor(state: DurableObjectState, env: Env) {
    super(state, env);
    createTables(state.storage.sql);
    // Lets the runtime answer keep-alive pings without waking the object.
    state.setWebSocketAutoResponse(new WebSocketRequestResponsePair("ping", "pong"));
  }

  // Called once by the Worker when the setup code is used.
  create(input: NewCommunity): void {
    const sql = this.ctx.storage.sql;
    if (sql.exec("SELECT 1 FROM meta WHERE name = 'name'").toArray().length > 0) {
      throw new Error("community already exists");
    }
    this.ctx.storage.transactionSync(() => {
      sql.exec("INSERT INTO meta (name, value) VALUES ('name', ?)", input.name);
      sql.exec("INSERT INTO members (public_key, role, profile) VALUES (?, 'admin', ?)", input.adminKey, input.adminProfile);
    });
  }

  // The owner's page asks for these through the Worker; no phone can reach them.
  summary(): CommunitySummary {
    return summarize(this.ctx.storage.sql);
  }

  backupRequest(): BackupRequest | null {
    return pendingBackup(this.ctx.storage.sql);
  }

  answerBackup(approve: boolean): void {
    decideBackup(this.ctx.storage.sql, approve);
  }

  recoveryCode(): Promise<string> {
    return issueRecovery(this.ctx.storage.sql);
  }

  // True when this object holds a mirrored copy of a community from another home.
  isCopy(): boolean {
    return this.ctx.storage.sql.exec("SELECT 1 FROM meta WHERE name = ?", ORIGIN_ID).toArray().length > 0;
  }

  deletesAt(): number | null {
    return plannedDeletion(this.ctx.storage.sql)?.at ?? null;
  }

  requestDeletion(request: DeletionRequest): Promise<DeletionOutcome> {
    return requestDeletion(this.ctx, this.env, request);
  }

  keep(): void {
    keepCommunity(this.ctx.storage.sql);
  }

  async fetch(request: Request): Promise<Response> {
    try {
      return await this.handle(request);
    } catch (error) {
      if (error instanceof HttpError) {
        return errorResponse(error);
      }
      // Only the error's name: its message could quote request data.
      console.error("unhandled error", error instanceof Error ? error.name : "unknown");
      return errorResponse(new HttpError(500, "internal error"));
    }
  }

  private async handle(request: Request): Promise<Response> {
    const sql = this.ctx.storage.sql;
    if (sql.exec("SELECT 1 FROM meta WHERE name = ?", DELETED_MARK).toArray().length > 0) {
      throw new HttpError(410, "this community was deleted");
    }
    if (sql.exec("SELECT 1 FROM meta WHERE name = 'name'").toArray().length === 0) {
      throw new HttpError(404, "no such community");
    }
    const path = new URL(request.url).pathname.replace(PATH_PREFIX, "") || "/";
    const { route, params } = findRoute(request.method, path);
    const body = await readBody(request, route.maxBody);
    const call: Call = { request, params, body, sql, state: this.ctx, env: this.env };
    if (route.who === "anyone") {
      return await route.handler(call);
    }
    if (route.who === "guest") {
      return await route.handler(call, await signedGuest(call));
    }
    const member = await signedMember(call);
    if (route.who === "admin") {
      requireAdmin(member);
    }
    return await route.handler(call, member);
  }

  async alarm(): Promise<void> {
    const planned = plannedDeletion(this.ctx.storage.sql);
    if (planned !== null && planned.at <= Date.now()) {
      await deleteCommunity(this.ctx, this.env);
      return;
    }
    await runCleanup(this.ctx);
    if (planned !== null) {
      await alarmBy(this.ctx, planned.at);
    }
  }

  webSocketMessage(socket: WebSocket): void {
    // The channel is one-way: messages go to the phone, nothing comes back.
    socket.close(1008, "this channel only sends");
  }

  webSocketClose(socket: WebSocket, code: number): void {
    // 1005 and 1006 describe a close, they cannot be sent as one.
    socket.close(code === 1005 || code === 1006 ? 1000 : code, "closed");
  }
}
