import { HttpError, errorResponse } from "./http";
import { handleReportPost, handleReportsGet } from "./reports";
import { handleWake } from "./wake";

export { ReportStore } from "./report-store";
export { WakeLimiter } from "./wake-limiter";

type Handler = (request: Request, env: Cloudflare.Env) => Promise<Response>;

const routes: Record<string, Record<string, Handler>> = {
  "/wake": { POST: handleWake },
  "/reports": { POST: handleReportPost, GET: handleReportsGet },
};

export default {
  async fetch(request: Request, env: Cloudflare.Env): Promise<Response> {
    try {
      const methods = routes[new URL(request.url).pathname];
      if (!methods) throw new HttpError(404, "not found");
      const handler = methods[request.method];
      if (!handler) throw new HttpError(405, "method not allowed", { Allow: Object.keys(methods).join(", ") });
      return await handler(request, env);
    } catch (error) {
      if (error instanceof HttpError) return errorResponse(error);
      // Only the error name is logged: messages could carry request content.
      console.error("unexpected error", error instanceof Error ? error.name : typeof error);
      return errorResponse(new HttpError(500, "internal error"));
    }
  },
} satisfies ExportedHandler<Cloudflare.Env>;
