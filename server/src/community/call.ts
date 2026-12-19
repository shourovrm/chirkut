export type Role = "admin" | "member";

export interface Member {
  publicKey: string;
  role: Role;
}

// A person with a guest pass: may write only to `memberKey`, and read only their own mailbox.
export interface Guest {
  publicKey: string;
  memberKey: string;
}

// Everything a request handler may need, already checked at the boundary.
export interface Call {
  request: Request;
  params: Record<string, string>;
  body: Uint8Array<ArrayBuffer>;
  sql: SqlStorage;
  state: DurableObjectState;
  env: Env;
}
