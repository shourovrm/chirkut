import { escapeHtml, pageWithScript } from "../setup/page";

const DOWNLOAD = "https://github.com/shourovrm/chirkut/releases/latest";

// The secrets of an invite link and of a contact code follow the #, which a browser never sends.
// So the page builds the link into the app on the phone, and this server does not see them. Only
// there is it known which of the two was opened.
const OPEN_IN_APP = `
const isContact = location.hash.startsWith("#contact=");
document.getElementById(isContact ? "contact" : "invite").hidden = false;
document.getElementById("open").href =
  (isContact ? "chirkut://contact?link=" : "chirkut://join?link=") + encodeURIComponent(location.href);`;

// What a browser shows for an invite link or a contact code.
export function linkPage(communityName: string): Response {
  const name = escapeHtml(communityName);
  const body = `<div id="invite" hidden><h1>Join ${name}</h1>
<p>${name} is a community on Chirkut, a private messenger.</p></div>
<div id="contact" hidden><h1>New contact</h1>
<p>Someone wants to chat with you on Chirkut, a private messenger.</p></div>
<p><a class="open" id="open" href="#">Open in Chirkut</a></p>
<p>No Chirkut on this phone yet? <a href="${DOWNLOAD}">Get the app</a>, then come back to this page.</p>`;
  return pageWithScript("Chirkut", body, OPEN_IN_APP);
}
