import { escapeHtml, pageWithScript } from "../setup/page";
import { LOGO } from "./logo";

// Each release carries the app under these two names, so the addresses stay the same.
const DOWNLOAD = "https://github.com/shourovrm/chirkut/releases/latest/download";

// The secrets of an invite link and of a contact code follow the #, which a browser never sends.
// So the page builds the link into the app on the phone, and this server does not see them. Only
// there is it known which of the two was opened.
const OPEN_IN_APP = `
const kind = ["contact", "guest"].find((name) => location.hash.startsWith("#" + name + "=")) ?? "invite";
document.getElementById(kind).hidden = false;
const targets = { invite: "chirkut://join?link=", contact: "chirkut://contact?link=", guest: "chirkut://guest?link=" };
document.getElementById("open").href = targets[kind] + encodeURIComponent(location.href);`;

// What a browser shows for an invite link or a contact code.
export function linkPage(communityName: string): Response {
  const name = escapeHtml(communityName);
  const body = `<main>${LOGO}<div id="invite" hidden><h1>Join ${name}</h1>
<p>A community on Chirkut, a private messenger.</p></div>
<div id="contact" hidden><h1>New contact</h1>
<p>Someone wants to chat with you on Chirkut, a private messenger.</p></div>
<div id="guest" hidden><h1>Chat as a guest</h1>
<p>Someone invited you to chat with them for a while on Chirkut, a private messenger.</p></div>
<p><a class="open" id="open" href="#">Open in Chirkut</a></p>
<p>No Chirkut yet?</p>
<p><a class="get" href="${DOWNLOAD}/chirkut-arm64-v8a.apk">Most phones (v8a)</a></p>
<p><a class="get" href="${DOWNLOAD}/chirkut-armeabi-v7a.apk">Older phones (32-bit)</a></p>
<p>Then come back to this page.</p></main>`;
  return pageWithScript("Chirkut", body, OPEN_IN_APP);
}
