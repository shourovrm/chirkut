import { qrSvg } from "./qr";

function escapeHtml(text: string): string {
  return text.replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;").replaceAll('"', "&quot;");
}

const STYLE = `body{font:16px/1.5 system-ui,sans-serif;max-width:32rem;margin:2rem auto;padding:0 1rem}
a.open{display:inline-block;padding:.75rem 1.25rem;background:#1a56db;color:#fff;border-radius:.5rem;text-decoration:none}
svg{width:16rem;height:16rem;display:block;margin:1.5rem 0}code{word-break:break-all}`;

function page(body: string): Response {
  const html = `<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Chirkut server</title><style>${STYLE}</style><body>${body}</body></html>`;
  return new Response(html, {
    headers: {
      "Content-Type": "text/html; charset=utf-8",
      "Cache-Control": "no-store",
      "Content-Security-Policy": "default-src 'none'; style-src 'unsafe-inline'",
    },
  });
}

// The code is only shown until it is used; after that the page says so.
export function setupPage(origin: string, code: string | null): Response {
  if (code === null) {
    return page("<h1>Chirkut server</h1><p>This server is set up. Open the Chirkut app to join the community.</p>");
  }
  const link = `chirkut://setup?server=${origin}&code=${code}`;
  return page(
    `<h1>Set up your Chirkut server</h1>
<p>Open this on the phone that will run the community. The code works once.</p>
<p><a class="open" href="${escapeHtml(link)}">Open in Chirkut</a></p>
<p>Or scan this code with the Chirkut app:</p>
${qrSvg(link)}
<p>Link: <code>${escapeHtml(link)}</code></p>`,
  );
}
