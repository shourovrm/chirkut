export type Role = "admin" | "member";

export interface Member {
  publicKey: string;
  role: Role;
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
