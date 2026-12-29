import { randomToken } from "../lib/bytes";
import { qrSvg } from "./qr";

export function escapeHtml(text: string): string {
  return text.replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;").replaceAll('"', "&quot;");
}

// The app's light and dark colours (docs/design-system.md).
const STYLE = `:root{color-scheme:light dark;--ground:#FAF8F3;--text:#162524;--muted:#536563;--primary:#007F7B;--on-primary:#FFFFFF;--danger:#B3261E}
@media (prefers-color-scheme:dark){:root{--ground:#0F1A1A;--text:#E3EEEC;--muted:#9DB3B0;--primary:#5CCFC8;--on-primary:#00302E;--danger:#FFB4AB}}
body{font:16px/1.5 system-ui,sans-serif;max-width:32rem;margin:2rem auto;padding:0 1rem;background:var(--ground);color:var(--text)}
a{color:var(--primary)}th{color:var(--muted)}
a.open,button{display:inline-block;padding:.75rem 1.25rem;background:var(--primary);color:var(--on-primary);border:0;border-radius:.75rem;text-decoration:none;font:inherit;font-weight:600;cursor:pointer}
button.danger{background:var(--danger)}input{display:block;width:100%;box-sizing:border-box;padding:.5rem;margin:.25rem 0 .75rem;font:inherit}
table{border-collapse:collapse;width:100%}th,td{text-align:left;padding:.25rem .5rem .25rem 0}section{margin:1.5rem 0}
main{text-align:center}main a{display:block!important}a.get{padding:.75rem 1.25rem;border:1px solid var(--muted);border-radius:.75rem;color:var(--text);text-decoration:none;font-weight:600}
svg.logo{width:6rem;height:6rem;margin:1rem auto}svg:not(.logo){width:16rem;height:16rem;display:block;margin:1.5rem 0}code{word-break:break-all}`;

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

// This page is public, so it never carries a setup code: only the owner is given one.
// The app looks for "This server is ready" to know that no community exists yet.
export function homePage(hasCommunity: boolean): Response {
  if (hasCommunity) {
    return page(
      '<h1>Chirkut server</h1><p>This server is set up. Open the Chirkut app to join a community.</p><p>The owner manages communities at <a href="/owner">/owner</a>.</p>',
    );
  }
  return page(
    '<h1>Chirkut server</h1><p>This server is ready. The owner starts its first community from the Chirkut app, or at <a href="/owner">/owner</a>.</p>',
  );
}
