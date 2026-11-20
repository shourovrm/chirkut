// An error that carries the HTTP answer for the caller.
export class HttpError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly headers: Record<string, string> = {},
  ) {
    super(message);
  }
}

export function jsonResponse(body: unknown, status = 200, headers: Record<string, string> = {}): Response {
  return Response.json(body, { status, headers });
}

export function errorResponse(error: HttpError): Response {
  return jsonResponse({ error: error.message }, error.status, error.headers);
}
