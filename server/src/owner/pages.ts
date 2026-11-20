import type { CommunitySummary } from "../community/owner";
import type { RegisteredCommunity } from "../setup/setup";
import { escapeHtml, linkHtml, page } from "../setup/page";

export interface CommunityRow extends RegisteredCommunity {
  summary: CommunitySummary;
}

const BACK = '<p><a href="/owner">Back to the communities</a></p>';

export function notConfiguredPage(): Response {
  return page(`<h1>Owner page</h1>
<p>The owner code is not set. Set it in the folder <code>server/</code>:</p>
<p><code>npx wrangler secret put OWNER_CODE</code></p>
<p>Choose a long random code and keep it in your password manager. Then reload this page.</p>`);
}

export function signInPage(): Response {
  return page(`<h1>Owner sign-in</h1>
<form method="post" action="/owner/sign-in">
<label>Owner code<input type="password" name="code" autocomplete="current-password" required></label>
<button>Sign in</button>
</form>`);
}

export function messagePage(status: number, message: string): Response {
  return page(`<h1>Owner page</h1><p>${escapeHtml(message)}</p>${BACK}`, status);
}

function idField(id: string): string {
  return `<input type="hidden" name="community" value="${escapeHtml(id)}">`;
}

function communitySection(row: CommunityRow): string {
  const created = new Date(row.createdAt).toISOString().slice(0, 10);
  return `<section>
<h2>${escapeHtml(row.name)}</h2>
<p>Created ${created}. ${row.summary.members} members, ${row.summary.admins} admins, ${row.summary.waiting} waiting.</p>
<form method="post" action="/owner/recover">${idField(row.id)}
<label>An old invite link of this community, or its community key<input name="key" required></label>
<button>Recover admin</button>
</form>
<form method="post" action="/owner/reset">${idField(row.id)}
<label>Type the community name to delete everything it holds<input name="name" autocomplete="off" required></label>
<button class="danger">Reset community</button>
</form>
</section>`;
}

export function dashboardPage(rows: CommunityRow[]): Response {
  const list = rows.length === 0 ? "<p>No communities yet.</p>" : rows.map(communitySection).join("");
  return page(`<h1>Communities</h1>
${list}
<form method="post" action="/owner/new-community"><button>New community</button></form>
<form method="post" action="/owner/sign-out"><button>Sign out</button></form>`);
}

export function newCommunityPage(link: string): Response {
  return page(`<h1>New community</h1>
<p>Open this on the phone that will run the community. The link works once, within a day.</p>
${linkHtml(link)}${BACK}`);
}

export function recoveryPage(name: string, link: string): Response {
  return page(`<h1>Recover admin of ${escapeHtml(name)}</h1>
<p>Open this on the new admin's phone. The link works once and makes that person an admin at once. A new link replaces an unused one.</p>
${linkHtml(link)}${BACK}`);
}
