import { randomToken } from "../lib/bytes";
import { qrSvg } from "./qr";

export function escapeHtml(text: string): string {
  return text.replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;").replaceAll('"', "&quot;");
}

const STYLE = `body{font:16px/1.5 system-ui,sans-serif;max-width:32rem;margin:2rem auto;padding:0 1rem}
a.open,button{display:inline-block;padding:.75rem 1.25rem;background:#1a56db;color:#fff;border:0;border-radius:.5rem;text-decoration:none;font:inherit;cursor:pointer}
button.danger{background:#b42318}input{display:block;width:100%;box-sizing:border-box;padding:.5rem;margin:.25rem 0 .75rem;font:inherit}
table{border-collapse:collapse;width:100%}th,td{text-align:left;padding:.25rem .5rem .25rem 0}section{margin:1.5rem 0}
svg{width:16rem;height:16rem;display:block;margin:1.5rem 0}code{word-break:break-all}`;

const POLICY = "default-src 'none'; style-src 'unsafe-inline'; form-action 'self'";

function htmlResponse(title: string, body: string, status: number, policy: string): Response {
  const html = `<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${escapeHtml(title)}</title><style>${STYLE}</style><body>${body}</body></html>`;
  return new Response(html, {
    status,
    headers: {
      "Content-Type": "text/html; charset=utf-8",
      "Cache-Control": "no-store",
      "Content-Security-Policy": policy,
    },
  });
}

export function page(body: string, status = 200): Response {
  return htmlResponse("Chirkut server", body, status, POLICY);
}

// A page with one script of our own. The nonce lets that script run and no other.
export function pageWithScript(title: string, body: string, script: string): Response {
  const nonce = randomToken(16);
  const policy = `${POLICY}; script-src 'nonce-${nonce}'`;
  return htmlResponse(title, `${body}<script nonce="${nonce}">${script}</script>`, 200, policy);
}

// A link to open on a phone, with its QR code.
export function linkHtml(link: string): string {
  return `<p><a class="open" href="${escapeHtml(link)}">Open in Chirkut</a></p>
<p>Or scan this code with the Chirkut app:</p>
${qrSvg(link)}
<p>Link: <code>${escapeHtml(link)}</code></p>`;
}

export function setupLink(origin: string, code: string): string {
  return `chirkut://setup?server=${origin}&code=${code}`;
}

// The code is only shown until it is used; after that the page says so.
export function setupPage(origin: string, code: string | null): Response {
  if (code === null) {
    return page(
      '<h1>Chirkut server</h1><p>This server is set up. Open the Chirkut app to join a community.</p><p>The owner manages communities at <a href="/owner">/owner</a>.</p>',
    );
  }
  return page(
    `<h1>Set up your Chirkut server</h1>
<p>Open this on the phone that will run the community. The code works once.</p>
${linkHtml(setupLink(origin, code))}`,
  );
}
