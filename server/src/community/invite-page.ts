import { escapeHtml, pageWithScript } from "../setup/page";

const DOWNLOAD = "https://github.com/shourovrm/chirkut/releases/latest";

// The invite code and the community secret follow the # of the link, which a browser never sends.
// So the page builds the link into the app on the phone, and this server does not see them.
const OPEN_IN_APP = `document.getElementById("open").href = "chirkut://join?link=" + encodeURIComponent(location.href);`;

// What a browser shows for an invite link.
export function invitePage(communityName: string): Response {
  const name = escapeHtml(communityName);
  const body = `<h1>Join ${name}</h1>
<p>${name} is a community on Chirkut, a private messenger.</p>
<p><a class="open" id="open" href="#">Open in Chirkut</a></p>
<p>No Chirkut on this phone yet? <a href="${DOWNLOAD}">Get the app</a>, then come back to this page.</p>`;
  return pageWithScript(`Join ${communityName} on Chirkut`, body, OPEN_IN_APP);
}
