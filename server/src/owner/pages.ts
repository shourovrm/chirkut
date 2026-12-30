import type { BackupRequest } from "../community/backup";
import type { CommunitySummary } from "../community/owner";
import type { RegisteredCommunity } from "../setup/setup";
import { escapeHtml, linkHtml, page, pageWithScript } from "../setup/page";

export interface CommunityRow extends RegisteredCommunity {
  summary: CommunitySummary;
  backupRequest: BackupRequest | null;
  deletesAt: number | null;
}

const BACK = '<p><a href="/owner">Back to the communities</a></p>';

// The community key is in the pasted link after "key=". It goes to the next page after the #,
// which a browser never sends, so the server only ever gets the community.
const SPLIT_LINK = `
const KEY_IN_LINK = /key=([\\w-]{43})/;
const BARE_KEY = /^[\\w-]{43}$/;
for (const form of document.querySelectorAll("form.recover")) {
  form.addEventListener("submit", (event) => {
    const field = form.querySelector("input[data-link]");
    const text = field.value.trim();
    const key = (KEY_IN_LINK.exec(text) || [])[1] || (BARE_KEY.test(text) ? text : null);
    if (key === null) {
      event.preventDefault();
      form.querySelector(".problem").hidden = false;
      return;
    }
    form.action = "/owner/recover#key=" + key;
    field.value = "";
  });
}`;

// The recovery link is put together here, from the key after the # and the code in the page.
const JOIN_LINK = `
const box = document.getElementById("recovery");
const key = new URLSearchParams(location.hash.slice(1)).get("key");
history.replaceState(null, "", location.pathname);
if (key === null) {
  document.getElementById("missing").hidden = false;
} else {
  const link = box.dataset.origin + "/c/" + box.dataset.community + "#invite=" + box.dataset.code + "&key=" + key;
  document.getElementById("open").href = "chirkut://join?link=" + encodeURIComponent(link);
  document.getElementById("link").textContent = link;
  box.hidden = false;
}`;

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

// The owner sees where the backup would be and which admin asked, as a short form of that
// admin's key: the owner cannot read the sealed names.
function backupForm(row: CommunityRow, request: BackupRequest | null): string {
  if (request === null) return "";
  return `<form method="post" action="/owner/backup">${idField(row.id)}
<p>Admin ${escapeHtml(request.by.slice(0, 8))} asks to keep a backup of this community at ${escapeHtml(request.address)}.</p>
<button name="answer" value="yes">Approve backup</button>
<button name="answer" value="no" class="danger">Decline backup</button>
</form>`;
}

function dateOf(time: number): string {
  return new Date(time).toISOString().slice(0, 10);
}

function keepForm(row: CommunityRow): string {
  if (row.deletesAt === null) return "";
  return `<form method="post" action="/owner/keep">${idField(row.id)}
<p>This community will be deleted on ${dateOf(row.deletesAt)}.</p>
<button>Keep community</button>
</form>`;
}

function communitySection(row: CommunityRow): string {
  const created = dateOf(row.createdAt);
  return `<section>
<h2>${escapeHtml(row.name)}</h2>
<p>Created ${created}. ${row.summary.members} members, ${row.summary.admins} admins, ${row.summary.waiting} waiting.</p>
${keepForm(row)}
${backupForm(row, row.backupRequest)}
<form class="recover" method="post" action="/owner/recover">${idField(row.id)}
<label>An old invite link of this community, or its community key<input data-link autocomplete="off" required></label>
<p class="problem" hidden>That is not an invite link of this community, and not a community key of 43 characters.</p>
<button>Recover admin</button>
</form>
<form method="post" action="/owner/reset">${idField(row.id)}
<label>Type the community name to delete everything it holds<input name="name" autocomplete="off" required></label>
<p>If others are in it and there is no backup copy, it is deleted after 7 days.</p>
<button class="danger">Delete community</button>
</form>
</section>`;
}

export function dashboardPage(rows: CommunityRow[]): Response {
  const list = rows.length === 0 ? "<p>No communities yet.</p>" : rows.map(communitySection).join("");
  const body = `<h1>Communities</h1>
${list}
<form method="post" action="/owner/new-community"><button>New community</button></form>
<form method="post" action="/owner/sign-out"><button>Sign out</button></form>`;
  return pageWithScript("Chirkut server", body, SPLIT_LINK);
}

export function newCommunityPage(link: string): Response {
  return page(`<h1>New community</h1>
<p>Open this on the phone that will run the community. The link works once, within a day.</p>
${linkHtml(link)}${BACK}`);
}

export interface Recovery {
  origin: string;
  id: string;
  name: string;
  code: string;
}

// The page has no QR code: the link is only complete in the browser, so it cannot be drawn here.
export function recoveryPage(recovery: Recovery): Response {
  const data = `data-origin="${escapeHtml(recovery.origin)}" data-community="${escapeHtml(recovery.id)}" data-code="${escapeHtml(recovery.code)}"`;
  const body = `<h1>Recover admin of ${escapeHtml(recovery.name)}</h1>
<p>Open this on the new admin's phone. The link works once and makes that person an admin at once. A new link replaces an unused one.</p>
<div id="recovery" ${data} hidden>
<p><a class="open" id="open" href="#">Open in Chirkut</a></p>
<p>Link: <code id="link"></code></p>
</div>
<p id="missing" hidden>This page needs the community key that was in the pasted link. Go back and paste the link again.</p>
${BACK}`;
  return pageWithScript("Chirkut server", body, JOIN_LINK);
}
