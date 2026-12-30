var __defProp = Object.defineProperty;
var __name = (target, value) => __defProp(target, "name", { value, configurable: true });

// src/lib/http.ts
var HttpError = class extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
  status;
  static {
    __name(this, "HttpError");
  }
};
function json(data, status = 200) {
  return Response.json(data, { status });
}
__name(json, "json");
function errorResponse(error) {
  return json({ error: error.message }, error.status);
}
__name(errorResponse, "errorResponse");
async function readBody(request, maxBytes) {
  const tooLarge = new HttpError(413, `body is larger than ${maxBytes} bytes`);
  if (Number(request.headers.get("Content-Length")) > maxBytes) {
    throw tooLarge;
  }
  if (!request.body) {
    return new Uint8Array(0);
  }
  const chunks = [];
  let total = 0;
  const reader = request.body.getReader();
  for (; ; ) {
    const { done, value } = await reader.read();
    if (done) {
      break;
    }
    total += value.byteLength;
    if (total > maxBytes) {
      await reader.cancel();
      throw tooLarge;
    }
    chunks.push(value);
  }
  const body = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) {
    body.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return body;
}
__name(readBody, "readBody");

// src/lib/limits.ts
var CLOCK_SKEW_SECONDS = 60;
var JSON_BODY_MAX_BYTES = 64 * 1024;
var MESSAGE_MAX_BYTES = 256 * 1024;
var MESSAGE_REQUEST_MAX_BYTES = Math.ceil(MESSAGE_MAX_BYTES * 4 / 3) + 1024;
var MAILBOX_MESSAGES_PER_MINUTE = 120;
var MAILBOX_PAGE_SIZE = 50;
var ACK_MAX_IDS = 100;
var MAILBOX_MAX_MESSAGES = 1e3;
var MAILBOX_COMMUNITY_MAX_MESSAGES = 2e4;
var FILE_MAX_BYTES = 30 * 1024 * 1024;
var FILE_CHUNK_BYTES = 1024 * 1024;
var FILES_PER_MEMBER_MAX_BYTES = 500 * 1024 * 1024;
var FILES_PER_COMMUNITY_MAX_BYTES = 4 * 1024 * 1024 * 1024;
var KEY_PACKAGE_MAX_CHARS = 8192;
var KEY_PACKAGES_MAX_STORED = 100;
var KEY_PACKAGE_TAKES_PER_HOUR = 10;
var PROFILE_MAX_CHARS = 16 * 1024;
var NAME_MAX_CHARS = 100;
var PUSH_ADDRESS_MAX_CHARS = 1024;
var RETENTION_MS = 30 * 24 * 60 * 60 * 1e3;
var CLEANUP_INTERVAL_MS = 24 * 60 * 60 * 1e3;
var TURN_TTL_SECONDS = 4 * 60 * 60;
var INVITE_LIFETIMES_SECONDS = [60 * 60, 24 * 60 * 60, 7 * 24 * 60 * 60];
var INVITE_DEFAULT_SECONDS = 24 * 60 * 60;
var INVITE_USES = [1, 50];
var GUEST_PASS_DAYS = [1, 7, 30];
var GUEST_PASSES_MAX_OPEN = 20;
var OWNER_SESSION_MS = 60 * 60 * 1e3;
var OWNER_SIGN_IN_FAILURES = 5;
var OWNER_SIGN_IN_WINDOW_MS = 15 * 60 * 1e3;
var OWNER_SETUP_CODE_MS = 24 * 60 * 60 * 1e3;

// src/lib/bytes.ts
function toBase64Url(bytes) {
  let binary = "";
  for (const byte of bytes) {
    binary += String.fromCharCode(byte);
  }
  return btoa(binary).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "");
}
__name(toBase64Url, "toBase64Url");
function fromBase64Url(text) {
  const standard = text.replaceAll("-", "+").replaceAll("_", "/");
  const padded = standard.padEnd(Math.ceil(standard.length / 4) * 4, "=");
  return Uint8Array.from(atob(padded), (character) => character.charCodeAt(0));
}
__name(fromBase64Url, "fromBase64Url");
async function sha256(bytes) {
  return new Uint8Array(await crypto.subtle.digest("SHA-256", bytes));
}
__name(sha256, "sha256");
function randomToken(byteCount) {
  return toBase64Url(crypto.getRandomValues(new Uint8Array(byteCount)));
}
__name(randomToken, "randomToken");
async function sameSecret(a, b) {
  const encoder = new TextEncoder();
  const [hashA, hashB] = await Promise.all([sha256(encoder.encode(a)), sha256(encoder.encode(b))]);
  return crypto.subtle.timingSafeEqual(hashA, hashB);
}
__name(sameSecret, "sameSecret");

// src/lib/validate.ts
var KEY_PATTERN = /^[\w-]{43}$/;
var BASE64URL_PATTERN = /^[\w-]+$/;
function parseObject(body) {
  let value;
  try {
    value = JSON.parse(new TextDecoder("utf-8", { fatal: true, ignoreBOM: false }).decode(body));
  } catch {
    throw new HttpError(400, "body must be JSON");
  }
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new HttpError(400, "body must be a JSON object");
  }
  return value;
}
__name(parseObject, "parseObject");
function textField(object, name, maxChars) {
  const value = object[name];
  if (typeof value !== "string" || value.length === 0 || value.length > maxChars) {
    throw new HttpError(400, `${name} must be text of 1 to ${maxChars} characters`);
  }
  return value;
}
__name(textField, "textField");
function optionalFlag(object, name) {
  const value = object[name];
  if (value !== void 0 && typeof value !== "boolean") {
    throw new HttpError(400, `${name} must be true or false`);
  }
  return value;
}
__name(optionalFlag, "optionalFlag");
function base64urlValue(value, name, maxChars) {
  if (typeof value !== "string" || value.length === 0 || value.length > maxChars || !BASE64URL_PATTERN.test(value)) {
    throw new HttpError(400, `${name} must be base64url of 1 to ${maxChars} characters`);
  }
  return value;
}
__name(base64urlValue, "base64urlValue");
function base64urlField(object, name, maxChars) {
  return base64urlValue(object[name], name, maxChars);
}
__name(base64urlField, "base64urlField");
function keyField(object, name) {
  const value = object[name];
  if (typeof value !== "string" || !KEY_PATTERN.test(value)) {
    throw new HttpError(400, `${name} must be 32 bytes as base64url`);
  }
  return value;
}
__name(keyField, "keyField");
function bytesField(object, name, maxBytes) {
  const text = base64urlField(object, name, Math.ceil(maxBytes * 4 / 3) + 4);
  let bytes;
  try {
    bytes = fromBase64Url(text);
  } catch {
    throw new HttpError(400, `${name} must be base64url`);
  }
  if (bytes.length > maxBytes) {
    throw new HttpError(413, `${name} is larger than ${maxBytes} bytes`);
  }
  return bytes;
}
__name(bytesField, "bytesField");

// src/setup/qr.ts
var LAYOUTS = [
  { ecPerBlock: 7, blocks: [[1, 19]], alignment: [] },
  { ecPerBlock: 10, blocks: [[1, 34]], alignment: [6, 18] },
  { ecPerBlock: 15, blocks: [[1, 55]], alignment: [6, 22] },
  { ecPerBlock: 20, blocks: [[1, 80]], alignment: [6, 26] },
  { ecPerBlock: 26, blocks: [[1, 108]], alignment: [6, 30] },
  { ecPerBlock: 18, blocks: [[2, 68]], alignment: [6, 34] },
  { ecPerBlock: 20, blocks: [[2, 78]], alignment: [6, 22, 38] },
  { ecPerBlock: 24, blocks: [[2, 97]], alignment: [6, 24, 42] },
  { ecPerBlock: 30, blocks: [[2, 116]], alignment: [6, 26, 46] },
  { ecPerBlock: 18, blocks: [[2, 68], [2, 69]], alignment: [6, 28, 50] }
];
function dataCapacity(layout) {
  return layout.blocks.reduce((total, [count2, size]) => total + count2 * size, 0);
}
__name(dataCapacity, "dataCapacity");
function toBits(value, length) {
  const bits = [];
  for (let i = length - 1; i >= 0; i--) {
    bits.push(value >>> i & 1);
  }
  return bits;
}
__name(toBits, "toBits");
function encodeData(text) {
  const bytes = new TextEncoder().encode(text);
  const version = LAYOUTS.findIndex((layout2, index) => {
    const countBits = index < 9 ? 8 : 16;
    return 4 + countBits + bytes.length * 8 <= dataCapacity(layout2) * 8;
  });
  if (version === -1) {
    throw new Error("text is too long for the QR encoder");
  }
  const layout = LAYOUTS[version];
  const bits = [...toBits(4, 4), ...toBits(bytes.length, version < 9 ? 8 : 16)];
  for (const byte of bytes) {
    bits.push(...toBits(byte, 8));
  }
  const capacityBits = dataCapacity(layout) * 8;
  bits.push(...toBits(0, Math.min(4, capacityBits - bits.length)));
  while (bits.length % 8 !== 0) {
    bits.push(0);
  }
  const codewords = [];
  for (let i = 0; i < bits.length; i += 8) {
    codewords.push(parseInt(bits.slice(i, i + 8).join(""), 2));
  }
  for (let pad = 236; codewords.length < dataCapacity(layout); pad ^= 236 ^ 17) {
    codewords.push(pad);
  }
  return { version: version + 1, codewords };
}
__name(encodeData, "encodeData");
var EXP = [];
var LOG = [];
for (let i = 0, value = 1; i < 255; i++) {
  EXP[i] = value;
  LOG[value] = i;
  value <<= 1;
  if (value & 256) {
    value ^= 285;
  }
}
function multiply(a, b) {
  return a === 0 || b === 0 ? 0 : EXP[(LOG[a] + LOG[b]) % 255];
}
__name(multiply, "multiply");
function reedSolomon(data, ecCount) {
  let generator = [1];
  for (let i = 0; i < ecCount; i++) {
    const next = Array.from({ length: generator.length + 1 }, () => 0);
    generator.forEach((coefficient, j) => {
      next[j] ^= coefficient;
      next[j + 1] ^= multiply(coefficient, EXP[i]);
    });
    generator = next;
  }
  const remainder = Array.from({ length: ecCount }, () => 0);
  for (const byte of data) {
    const factor = byte ^ remainder[0];
    remainder.shift();
    remainder.push(0);
    for (let j = 0; j < ecCount; j++) {
      remainder[j] ^= multiply(generator[j + 1], factor);
    }
  }
  return remainder;
}
__name(reedSolomon, "reedSolomon");
function interleave(codewords, layout) {
  const dataBlocks = [];
  let offset = 0;
  for (const [count2, size] of layout.blocks) {
    for (let i = 0; i < count2; i++) {
      dataBlocks.push(codewords.slice(offset, offset + size));
      offset += size;
    }
  }
  const ecBlocks = dataBlocks.map((block) => reedSolomon(block, layout.ecPerBlock));
  const result = [];
  const longest = Math.max(...dataBlocks.map((block) => block.length));
  for (let i = 0; i < longest; i++) {
    for (const block of dataBlocks) {
      if (i < block.length) {
        result.push(block[i]);
      }
    }
  }
  for (let i = 0; i < layout.ecPerBlock; i++) {
    for (const block of ecBlocks) {
      result.push(block[i]);
    }
  }
  return result;
}
__name(interleave, "interleave");
function bch(value, remainderBits, generator) {
  let remainder = value;
  for (let i = 0; i < remainderBits; i++) {
    remainder = remainder << 1 ^ (remainder >>> remainderBits - 1) * generator;
  }
  return value << remainderBits | remainder;
}
__name(bch, "bch");
function createGrid(size) {
  const blank = /* @__PURE__ */ __name(() => Array.from({ length: size }, () => Array.from({ length: size }, () => false)), "blank");
  return { size, dark: blank(), reserved: blank() };
}
__name(createGrid, "createGrid");
function setFunction(grid, x, y, value) {
  if (x < 0 || y < 0 || x >= grid.size || y >= grid.size) {
    return;
  }
  grid.dark[y][x] = value;
  grid.reserved[y][x] = true;
}
__name(setFunction, "setFunction");
function drawTiming(grid) {
  for (let i = 0; i < grid.size; i++) {
    setFunction(grid, 6, i, i % 2 === 0);
    setFunction(grid, i, 6, i % 2 === 0);
  }
}
__name(drawTiming, "drawTiming");
function drawSquares(grid, [x, y], radius, isDark) {
  for (let dy = -radius; dy <= radius; dy++) {
    for (let dx = -radius; dx <= radius; dx++) {
      setFunction(grid, x + dx, y + dy, isDark(Math.max(Math.abs(dx), Math.abs(dy))));
    }
  }
}
__name(drawSquares, "drawSquares");
function drawFinders(grid) {
  const far = grid.size - 4;
  for (const center of [[3, 3], [far, 3], [3, far]]) {
    drawSquares(grid, center, 4, (distance) => distance !== 2 && distance !== 4);
  }
}
__name(drawFinders, "drawFinders");
function overlapsFinder(i, j, last) {
  return i === 0 && (j === 0 || j === last) || i === last && j === 0;
}
__name(overlapsFinder, "overlapsFinder");
function drawAlignment(grid, version) {
  const centers = LAYOUTS[version - 1].alignment;
  for (const [i, x] of centers.entries()) {
    for (const [j, y] of centers.entries()) {
      if (!overlapsFinder(i, j, centers.length - 1)) {
        drawSquares(grid, [x, y], 2, (distance) => distance !== 1);
      }
    }
  }
}
__name(drawAlignment, "drawAlignment");
function drawFormat(grid) {
  const { size } = grid;
  const format = bch(8, 10, 1335) ^ 21522;
  const bit = /* @__PURE__ */ __name((i) => (format >>> i & 1) === 1, "bit");
  for (let i = 0; i <= 5; i++) setFunction(grid, 8, i, bit(i));
  setFunction(grid, 8, 7, bit(6));
  setFunction(grid, 8, 8, bit(7));
  setFunction(grid, 7, 8, bit(8));
  for (let i = 9; i < 15; i++) setFunction(grid, 14 - i, 8, bit(i));
  for (let i = 0; i < 8; i++) setFunction(grid, size - 1 - i, 8, bit(i));
  for (let i = 8; i < 15; i++) setFunction(grid, 8, size - 15 + i, bit(i));
  setFunction(grid, 8, size - 8, true);
}
__name(drawFormat, "drawFormat");
function drawVersion(grid, version) {
  if (version < 7) {
    return;
  }
  const bits = bch(version, 12, 7973);
  for (let i = 0; i < 18; i++) {
    const value = (bits >>> i & 1) === 1;
    const a = grid.size - 11 + i % 3;
    const b = Math.floor(i / 3);
    setFunction(grid, a, b, value);
    setFunction(grid, b, a, value);
  }
}
__name(drawVersion, "drawVersion");
function stripPositions(size, right) {
  const upward = (right + 1 & 2) === 0;
  const positions = [];
  for (let step = 0; step < size; step++) {
    const y = upward ? size - 1 - step : step;
    positions.push([right, y], [right - 1, y]);
  }
  return positions;
}
__name(stripPositions, "stripPositions");
function dataPositions(grid) {
  const strips = Array.from({ length: (grid.size - 1) / 2 }, (_, i) => grid.size - 1 - 2 * i);
  return strips.map((right) => right <= 6 ? right - 1 : right).flatMap((right) => stripPositions(grid.size, right)).filter(([x, y]) => !grid.reserved[y][x]);
}
__name(dataPositions, "dataPositions");
function applyMask(x, y, bit) {
  return bit !== ((x + y) % 2 === 0);
}
__name(applyMask, "applyMask");
function placeData(grid, codewords) {
  dataPositions(grid).forEach(([x, y], index) => {
    const bit = index < codewords.length * 8 && (codewords[index >>> 3] >>> 7 - (index & 7) & 1) === 1;
    grid.dark[y][x] = applyMask(x, y, bit);
  });
}
__name(placeData, "placeData");
function buildMatrix(version, codewords) {
  const grid = createGrid(17 + 4 * version);
  drawTiming(grid);
  drawFinders(grid);
  drawAlignment(grid, version);
  drawFormat(grid);
  drawVersion(grid, version);
  placeData(grid, codewords);
  return grid.dark;
}
__name(buildMatrix, "buildMatrix");
function qrMatrix(text) {
  const { version, codewords } = encodeData(text);
  return buildMatrix(version, interleave(codewords, LAYOUTS[version - 1]));
}
__name(qrMatrix, "qrMatrix");
function qrSvg(text) {
  const matrix = qrMatrix(text);
  const quietZone = 4;
  const side = matrix.length + 2 * quietZone;
  let path = "";
  for (const [y, row] of matrix.entries()) {
    for (const [x, isDark] of row.entries()) {
      if (isDark) {
        path += `M${x + quietZone} ${y + quietZone}h1v1h-1z`;
      }
    }
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${side} ${side}" role="img" aria-label="QR code of the setup link" shape-rendering="crispEdges"><rect width="${side}" height="${side}" fill="#fff"/><path d="${path}" fill="#000"/></svg>`;
}
__name(qrSvg, "qrSvg");

// src/setup/page.ts
function escapeHtml(text) {
  return text.replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;").replaceAll('"', "&quot;");
}
__name(escapeHtml, "escapeHtml");
var STYLE = `:root{color-scheme:light dark;--ground:#FAF8F3;--text:#162524;--muted:#536563;--primary:#007F7B;--on-primary:#FFFFFF;--danger:#B3261E}
@media (prefers-color-scheme:dark){:root{--ground:#0F1A1A;--text:#E3EEEC;--muted:#9DB3B0;--primary:#5CCFC8;--on-primary:#00302E;--danger:#FFB4AB}}
body{font:16px/1.5 system-ui,sans-serif;max-width:32rem;margin:2rem auto;padding:0 1rem;background:var(--ground);color:var(--text)}
a{color:var(--primary)}th{color:var(--muted)}
a.open,button{display:inline-block;padding:.75rem 1.25rem;background:var(--primary);color:var(--on-primary);border:0;border-radius:.75rem;text-decoration:none;font:inherit;font-weight:600;cursor:pointer}
button.danger{background:var(--danger)}input{display:block;width:100%;box-sizing:border-box;padding:.5rem;margin:.25rem 0 .75rem;font:inherit}
table{border-collapse:collapse;width:100%}th,td{text-align:left;padding:.25rem .5rem .25rem 0}section{margin:1.5rem 0}
main{text-align:center}main a{display:block!important}a.get{padding:.75rem 1.25rem;border:1px solid var(--muted);border-radius:.75rem;color:var(--text);text-decoration:none;font-weight:600}
svg.logo{width:6rem;height:6rem;margin:1rem auto}svg:not(.logo){width:16rem;height:16rem;display:block;margin:1.5rem 0}code{word-break:break-all}`;
var POLICY = "default-src 'none'; style-src 'unsafe-inline'; form-action 'self'";
function htmlResponse(title, body, status, policy) {
  const html = `<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${escapeHtml(title)}</title><style>${STYLE}</style><body>${body}</body></html>`;
  return new Response(html, {
    status,
    headers: {
      "Content-Type": "text/html; charset=utf-8",
      "Cache-Control": "no-store",
      "Content-Security-Policy": policy
    }
  });
}
__name(htmlResponse, "htmlResponse");
function page(body, status = 200) {
  return htmlResponse("Chirkut server", body, status, POLICY);
}
__name(page, "page");
function pageWithScript(title, body, script) {
  const nonce = randomToken(16);
  const policy = `${POLICY}; script-src 'nonce-${nonce}'`;
  return htmlResponse(title, `${body}<script nonce="${nonce}">${script}<\/script>`, 200, policy);
}
__name(pageWithScript, "pageWithScript");
function linkHtml(link) {
  return `<p><a class="open" href="${escapeHtml(link)}">Open in Chirkut</a></p>
<p>Or scan this code with the Chirkut app:</p>
${qrSvg(link)}
<p>Link: <code>${escapeHtml(link)}</code></p>`;
}
__name(linkHtml, "linkHtml");
function setupLink(origin, code) {
  return `chirkut://setup?server=${origin}&code=${code}`;
}
__name(setupLink, "setupLink");
function homePage(hasCommunity) {
  if (hasCommunity) {
    return page(
      '<h1>Chirkut server</h1><p>This server is set up. Open the Chirkut app to join a community.</p><p>The owner manages communities at <a href="/owner">/owner</a>.</p>'
    );
  }
  return page(
    '<h1>Chirkut server</h1><p>This server is ready. The owner starts its first community from the Chirkut app, or at <a href="/owner">/owner</a>.</p>'
  );
}
__name(homePage, "homePage");

// src/owner/code.ts
var BEARER = "Bearer ";
async function requireOwnerCode(request, env) {
  const authorization = request.headers.get("Authorization") ?? "";
  const attempt = authorization.startsWith(BEARER) ? authorization.slice(BEARER.length) : "";
  const setup = env.SETUP.getByName("setup");
  const outcome = await setup.signIn(request.headers.get("CF-Connecting-IP") ?? "unknown", attempt);
  if (outcome === "limited") {
    throw new HttpError(429, "too many wrong codes, try again in a while");
  }
  if (outcome === "wrong") {
    throw new HttpError(403, "that is not the owner code");
  }
}
__name(requireOwnerCode, "requireOwnerCode");

// src/owner/communities.ts
var COMMUNITIES_PATH = "/owner/communities";
var ONE_COMMUNITY = /^\/owner\/communities\/([\w-]{22})\/(delete|keep|backup)$/;
async function listed(env) {
  const registered = await env.SETUP.getByName("setup").communities();
  const communities = await Promise.all(
    registered.map(async ({ id, name }) => {
      const community = env.COMMUNITY.getByName(id);
      const { members } = await community.summary();
      const deletesAt = await community.deletesAt() ?? void 0;
      const copyAskedBy = (await community.backupRequest())?.by;
      return { id, name, members, isCopy: await community.isCopy(), deletesAt, copyAskedBy };
    })
  );
  return json({ communities });
}
__name(listed, "listed");
async function sentFields(request) {
  const body = await readBody(request, JSON_BODY_MAX_BYTES);
  return body.length === 0 ? {} : parseObject(body);
}
__name(sentFields, "sentFields");
async function remove({ request, env, entry }) {
  const { by } = await sentFields(request);
  const outcome = await env.COMMUNITY.getByName(entry.id).requestDeletion({
    id: entry.id,
    origin: new URL(request.url).origin,
    by: typeof by === "string" ? by : void 0
  });
  return json(outcome);
}
__name(remove, "remove");
async function keep({ env, entry }) {
  await env.COMMUNITY.getByName(entry.id).keep();
  return json({ ok: true });
}
__name(keep, "keep");
async function answerBackup({ request, env, entry }) {
  const { approve } = await sentFields(request);
  if (typeof approve !== "boolean") {
    throw new HttpError(400, "approve must be true or false");
  }
  const community = env.COMMUNITY.getByName(entry.id);
  if (await community.backupRequest() === null) {
    throw new HttpError(404, "no backup waits for an answer");
  }
  await community.answerBackup(approve);
  return json({ ok: true });
}
__name(answerBackup, "answerBackup");
var ACTIONS = { delete: remove, keep, backup: answerBackup };
async function handleCommunities(request, env) {
  await requireOwnerCode(request, env);
  const { pathname } = new URL(request.url);
  if (pathname === COMMUNITIES_PATH && request.method === "GET") {
    return listed(env);
  }
  const [, id, action] = ONE_COMMUNITY.exec(pathname) ?? [];
  const entry = (await env.SETUP.getByName("setup").communities()).find((community) => community.id === id);
  if (!entry || request.method !== "POST") {
    throw new HttpError(404, "no such community");
  }
  return ACTIONS[action]({ request, env, entry });
}
__name(handleCommunities, "handleCommunities");

// src/owner/pages.ts
var BACK = '<p><a href="/owner">Back to the communities</a></p>';
var SPLIT_LINK = `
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
var JOIN_LINK = `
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
function notConfiguredPage() {
  return page(`<h1>Owner page</h1>
<p>The owner code is not set. Set it in the folder <code>server/</code>:</p>
<p><code>npx wrangler secret put OWNER_CODE</code></p>
<p>Choose a long random code and keep it in your password manager. Then reload this page.</p>`);
}
__name(notConfiguredPage, "notConfiguredPage");
function signInPage() {
  return page(`<h1>Owner sign-in</h1>
<form method="post" action="/owner/sign-in">
<label>Owner code<input type="password" name="code" autocomplete="current-password" required></label>
<button>Sign in</button>
</form>`);
}
__name(signInPage, "signInPage");
function messagePage(status, message) {
  return page(`<h1>Owner page</h1><p>${escapeHtml(message)}</p>${BACK}`, status);
}
__name(messagePage, "messagePage");
function idField(id) {
  return `<input type="hidden" name="community" value="${escapeHtml(id)}">`;
}
__name(idField, "idField");
function backupForm(row, request) {
  if (request === null) return "";
  return `<form method="post" action="/owner/backup">${idField(row.id)}
<p>Admin ${escapeHtml(request.by.slice(0, 8))} asks to keep a backup of this community at ${escapeHtml(request.address)}.</p>
<button name="answer" value="yes">Approve backup</button>
<button name="answer" value="no" class="danger">Decline backup</button>
</form>`;
}
__name(backupForm, "backupForm");
function dateOf(time) {
  return new Date(time).toISOString().slice(0, 10);
}
__name(dateOf, "dateOf");
function keepForm(row) {
  if (row.deletesAt === null) return "";
  return `<form method="post" action="/owner/keep">${idField(row.id)}
<p>This community will be deleted on ${dateOf(row.deletesAt)}.</p>
<button>Keep community</button>
</form>`;
}
__name(keepForm, "keepForm");
function communitySection(row) {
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
__name(communitySection, "communitySection");
function dashboardPage(rows) {
  const list = rows.length === 0 ? "<p>No communities yet.</p>" : rows.map(communitySection).join("");
  const body = `<h1>Communities</h1>
${list}
<form method="post" action="/owner/new-community"><button>New community</button></form>
<form method="post" action="/owner/sign-out"><button>Sign out</button></form>`;
  return pageWithScript("Chirkut server", body, SPLIT_LINK);
}
__name(dashboardPage, "dashboardPage");
function newCommunityPage(link) {
  return page(`<h1>New community</h1>
<p>Open this on the phone that will run the community. The link works once, within a day.</p>
${linkHtml(link)}${BACK}`);
}
__name(newCommunityPage, "newCommunityPage");
function recoveryPage(recovery) {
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
__name(recoveryPage, "recoveryPage");

// src/owner/owner.ts
var COOKIE = "__Host-owner";
var COMMUNITY_ID = /^[\w-]{22}$/;
var SETUP_CODE_PATH = "/owner/setup-code";
async function formOf(request) {
  return new URLSearchParams(new TextDecoder().decode(await readBody(request, JSON_BODY_MAX_BYTES)));
}
__name(formOf, "formOf");
function sessionOf(request) {
  for (const part of (request.headers.get("Cookie") ?? "").split("; ")) {
    if (part.startsWith(`${COOKIE}=`)) {
      return part.slice(COOKIE.length + 1);
    }
  }
  return "";
}
__name(sessionOf, "sessionOf");
function cookie(value, maxAgeSeconds) {
  return `${COOKIE}=${value}; Path=/; HttpOnly; Secure; SameSite=Strict; Max-Age=${maxAgeSeconds}`;
}
__name(cookie, "cookie");
function redirectToOwner(setCookie) {
  const headers = new Headers({ Location: "/owner" });
  if (setCookie) {
    headers.set("Set-Cookie", setCookie);
  }
  return new Response(null, { status: 303, headers });
}
__name(redirectToOwner, "redirectToOwner");
async function signIn(request, env) {
  const setup = env.SETUP.getByName("setup");
  const address = request.headers.get("CF-Connecting-IP") ?? "unknown";
  const outcome = await setup.signIn(address, (await formOf(request)).get("code") ?? "");
  if (outcome === "limited") {
    throw new HttpError(429, "Too many wrong codes. Try again in a while.");
  }
  if (outcome === "wrong") {
    throw new HttpError(403, "That is not the owner code.");
  }
  return redirectToOwner(cookie(await setup.startSession(), 3600));
}
__name(signIn, "signIn");
async function listCommunities(env) {
  const registered = await env.SETUP.getByName("setup").communities();
  return Promise.all(
    registered.map(async (entry) => {
      const community = env.COMMUNITY.getByName(entry.id);
      return {
        ...entry,
        summary: await community.summary(),
        backupRequest: await community.backupRequest(),
        deletesAt: await community.deletesAt()
      };
    })
  );
}
__name(listCommunities, "listCommunities");
async function registeredCommunity(env, form) {
  const id = form.get("community") ?? "";
  const found = (await env.SETUP.getByName("setup").communities()).find((entry) => entry.id === id);
  if (!COMMUNITY_ID.test(id) || !found) {
    throw new HttpError(404, "No such community.");
  }
  return found;
}
__name(registeredCommunity, "registeredCommunity");
async function newCommunity(request, env) {
  const code = await env.SETUP.getByName("setup").issueCode();
  return newCommunityPage(setupLink(new URL(request.url).origin, code));
}
__name(newCommunity, "newCommunity");
async function recover(request, env) {
  const form = await formOf(request);
  if (form.has("key")) {
    throw new HttpError(400, "The community key must not be sent to the server. Use the form on the owner page.");
  }
  const entry = await registeredCommunity(env, form);
  const code = await env.COMMUNITY.getByName(entry.id).recoveryCode();
  return recoveryPage({ origin: new URL(request.url).origin, id: entry.id, name: entry.name, code });
}
__name(recover, "recover");
async function answerBackup2(request, env) {
  const form = await formOf(request);
  const entry = await registeredCommunity(env, form);
  await env.COMMUNITY.getByName(entry.id).answerBackup(form.get("answer") === "yes");
  return redirectToOwner();
}
__name(answerBackup2, "answerBackup");
async function keep2(request, env) {
  const entry = await registeredCommunity(env, await formOf(request));
  await env.COMMUNITY.getByName(entry.id).keep();
  return redirectToOwner();
}
__name(keep2, "keep");
async function reset(request, env) {
  const form = await formOf(request);
  const entry = await registeredCommunity(env, form);
  if (form.get("name") !== entry.name) {
    throw new HttpError(400, "The name did not match, so nothing was deleted.");
  }
  await env.COMMUNITY.getByName(entry.id).requestDeletion({ id: entry.id, origin: new URL(request.url).origin });
  return redirectToOwner();
}
__name(reset, "reset");
async function signedIn(request, env, method, pathname) {
  if (pathname === "/owner" && method === "GET") {
    return dashboardPage(await listCommunities(env));
  }
  if (method !== "POST") {
    throw new HttpError(404, "No such page.");
  }
  switch (pathname) {
    case "/owner/new-community":
      return newCommunity(request, env);
    case "/owner/recover":
      return recover(request, env);
    case "/owner/backup":
      return answerBackup2(request, env);
    case "/owner/reset":
      return reset(request, env);
    case "/owner/keep":
      return keep2(request, env);
    case "/owner/sign-out":
      return redirectToOwner(cookie("", 0));
    default:
      throw new HttpError(404, "No such page.");
  }
}
__name(signedIn, "signedIn");
async function dispatch(request, env) {
  const { pathname } = new URL(request.url);
  if (pathname === "/owner/sign-in" && request.method === "POST") {
    return signIn(request, env);
  }
  if (!await env.SETUP.getByName("setup").isSession(sessionOf(request))) {
    if (pathname === "/owner" && request.method === "GET") {
      return signInPage();
    }
    throw new HttpError(401, "Sign in first.");
  }
  return signedIn(request, env, request.method, pathname);
}
__name(dispatch, "dispatch");
async function issueSetupCode(request, env) {
  if (request.method !== "POST") {
    throw new HttpError(405, "method not allowed here");
  }
  await requireOwnerCode(request, env);
  return json({ code: await env.SETUP.getByName("setup").issueCode() });
}
__name(issueSetupCode, "issueSetupCode");
async function handleOwner(request, env) {
  const { pathname } = new URL(request.url);
  if (pathname === SETUP_CODE_PATH) {
    return issueSetupCode(request, env);
  }
  if (pathname === COMMUNITIES_PATH || pathname.startsWith(`${COMMUNITIES_PATH}/`)) {
    return handleCommunities(request, env);
  }
  if (!env.OWNER_CODE) {
    return notConfiguredPage();
  }
  try {
    return await dispatch(request, env);
  } catch (error) {
    if (error instanceof HttpError) {
      return messagePage(error.status, error.message);
    }
    throw error;
  }
}
__name(handleOwner, "handleOwner");

// src/community/community.ts
import { DurableObject } from "cloudflare:workers";

// src/community/cleanup.ts
async function alarmBy(state, time) {
  const pending = await state.storage.getAlarm();
  if (pending === null || pending > time) {
    await state.storage.setAlarm(time);
  }
}
__name(alarmBy, "alarmBy");
async function scheduleCleanup(state) {
  await alarmBy(state, Date.now() + CLEANUP_INTERVAL_MS);
}
__name(scheduleCleanup, "scheduleCleanup");
function holdsExpirable(sql) {
  const row = sql.exec("SELECT EXISTS (SELECT 1 FROM messages) OR EXISTS (SELECT 1 FROM files) OR EXISTS (SELECT 1 FROM guests) AS found").one();
  return row.found === 1;
}
__name(holdsExpirable, "holdsExpirable");
async function runCleanup(state) {
  const sql = state.storage.sql;
  const now = Date.now();
  const cutoff = now - RETENTION_MS;
  sql.exec("DELETE FROM messages WHERE received_at < ?", cutoff);
  sql.exec("DELETE FROM file_chunks WHERE file_id IN (SELECT id FROM files WHERE created_at < ?)", cutoff);
  sql.exec("DELETE FROM files WHERE created_at < ?", cutoff);
  sql.exec("DELETE FROM file_owners WHERE file_id NOT IN (SELECT id FROM files)");
  sql.exec("DELETE FROM key_package_takes WHERE hour < ?", Math.floor(now / 36e5));
  dropEndedGuests(sql);
  sql.exec("DELETE FROM mailbox_rate WHERE minute < ?", Math.floor(now / 6e4) - 1);
  if (holdsExpirable(sql)) {
    await state.storage.setAlarm(now + CLEANUP_INTERVAL_MS);
  }
}
__name(runCleanup, "runCleanup");

// src/community/guests.ts
var DAY_MS = 24 * 60 * 60 * 1e3;
function hashOf(pass) {
  return sha256(new TextEncoder().encode(pass)).then(toBase64Url);
}
__name(hashOf, "hashOf");
async function createGuestPass(call, member) {
  const days = parseObject(call.body).days;
  if (typeof days !== "number" || !GUEST_PASS_DAYS.includes(days)) {
    throw new HttpError(400, `days must be one of ${GUEST_PASS_DAYS.join(", ")}`);
  }
  const now = Date.now();
  const open2 = call.sql.exec("SELECT count(*) AS total FROM guests WHERE member_key = ? AND expires_at > ?", member.publicKey, now).one().total;
  if (open2 >= GUEST_PASSES_MAX_OPEN) {
    throw new HttpError(429, `a member can have at most ${GUEST_PASSES_MAX_OPEN} guest passes open`);
  }
  const pass = randomToken(32);
  const expiresAt = now + days * DAY_MS;
  call.sql.exec("INSERT INTO guests (pass_hash, member_key, expires_at) VALUES (?, ?, ?)", await hashOf(pass), member.publicKey, expiresAt);
  await scheduleCleanup(call.state);
  return json({ pass, expiresAt }, 201);
}
__name(createGuestPass, "createGuestPass");
function listGuestPasses(call, member) {
  const rows = call.sql.exec(
    "SELECT guest_key, expires_at FROM guests WHERE member_key = ? AND expires_at > ? ORDER BY rowid",
    member.publicKey,
    Date.now()
  ).toArray();
  return json({ guests: rows.map((row) => ({ guestKey: row.guest_key, expiresAt: row.expires_at })) });
}
__name(listGuestPasses, "listGuestPasses");
async function redeemGuestPass(call) {
  const body = parseObject(call.body);
  const pass = textField(body, "pass", 64);
  const guestKey = keyField(body, "publicKey");
  const tokenHash = keyField(body, "deliveryTokenHash");
  const found = call.sql.exec(
    "SELECT member_key, expires_at, guest_key FROM guests WHERE pass_hash = ? AND expires_at > ?",
    await hashOf(pass),
    Date.now()
  ).toArray()[0];
  if (!found) {
    throw new HttpError(404, "this guest pass is unknown or has ended");
  }
  if (found.guest_key !== null && found.guest_key !== guestKey) {
    throw new HttpError(409, "this guest pass is already in use");
  }
  call.sql.exec("UPDATE guests SET guest_key = ?, token_hash = ? WHERE pass_hash = ?", guestKey, tokenHash, await hashOf(pass));
  return json({ memberKey: found.member_key, expiresAt: found.expires_at });
}
__name(redeemGuestPass, "redeemGuestPass");
function endGuestPass(call, member) {
  const ended = call.sql.exec("DELETE FROM guests WHERE guest_key = ? AND member_key = ? RETURNING guest_key", call.params.key, member.publicKey).toArray();
  if (ended.length === 0) {
    throw new HttpError(404, "you have no guest with that key");
  }
  dropMailbox(call.sql, call.params.key);
  return json({ ok: true });
}
__name(endGuestPass, "endGuestPass");
function guestOf(sql, publicKey) {
  const rows = sql.exec("SELECT member_key FROM guests WHERE guest_key = ? AND expires_at > ?", publicKey, Date.now()).toArray();
  return rows.length === 0 ? null : { publicKey, memberKey: rows[0].member_key };
}
__name(guestOf, "guestOf");
function guestTokenHash(sql, guestKey) {
  const rows = sql.exec("SELECT token_hash FROM guests WHERE guest_key = ? AND expires_at > ?", guestKey, Date.now()).toArray();
  return rows[0]?.token_hash ?? null;
}
__name(guestTokenHash, "guestTokenHash");
function dropMailbox(sql, guestKey) {
  sql.exec("DELETE FROM messages WHERE recipient = ?", guestKey);
  sql.exec("DELETE FROM mailbox_rate WHERE recipient = ?", guestKey);
}
__name(dropMailbox, "dropMailbox");
function dropEndedGuests(sql) {
  const ended = sql.exec("DELETE FROM guests WHERE expires_at <= ? RETURNING guest_key", Date.now()).toArray();
  for (const row of ended) {
    if (row.guest_key) dropMailbox(sql, row.guest_key);
  }
}
__name(dropEndedGuests, "dropEndedGuests");
function dropGuestsOf(sql, memberKey) {
  const ended = sql.exec("DELETE FROM guests WHERE member_key = ? RETURNING guest_key", memberKey).toArray();
  for (const row of ended) {
    if (row.guest_key) dropMailbox(sql, row.guest_key);
  }
}
__name(dropGuestsOf, "dropGuestsOf");

// src/community/wake.ts
async function wake(env, pushAddress, urgent) {
  if (!env.RELAY_URL) {
    return;
  }
  try {
    const response = await fetch(new URL("/wake", env.RELAY_URL), {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(urgent ? { pushAddress, urgent } : { pushAddress }),
      signal: AbortSignal.timeout(3e3)
    });
    if (!response.ok) {
      console.error("push relay refused the wake-up", response.status);
    }
  } catch (error) {
    console.error("push relay unreachable", error instanceof Error ? error.name : "unknown error");
  }
}
__name(wake, "wake");

// src/community/schema.ts
var STATEMENTS = [
  "CREATE TABLE IF NOT EXISTS meta (name TEXT PRIMARY KEY, value TEXT NOT NULL)",
  // role is 'admin', 'member' or 'pending' (asked to join, not yet approved)
  `CREATE TABLE IF NOT EXISTS members (
    public_key TEXT PRIMARY KEY,
    role TEXT NOT NULL,
    profile TEXT NOT NULL,
    token_hash TEXT,
    push_address TEXT
  )`,
  `CREATE TABLE IF NOT EXISTS messages (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    recipient TEXT NOT NULL,
    body BLOB NOT NULL,
    received_at INTEGER NOT NULL
  )`,
  "CREATE INDEX IF NOT EXISTS messages_by_recipient ON messages (recipient, id)",
  `CREATE TABLE IF NOT EXISTS mailbox_rate (
    recipient TEXT PRIMARY KEY,
    minute INTEGER NOT NULL,
    sent INTEGER NOT NULL
  )`,
  `CREATE TABLE IF NOT EXISTS key_packages (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    owner TEXT NOT NULL,
    data TEXT NOT NULL
  )`,
  "CREATE INDEX IF NOT EXISTS key_packages_by_owner ON key_packages (owner, id)",
  // Handed out again and again when no ordinary package is left; one per member.
  "CREATE TABLE IF NOT EXISTS last_resort_key_packages (owner TEXT PRIMARY KEY, data TEXT NOT NULL)",
  // Takes of one member's packages by one taker in one hour; taker is a member key or 'token'.
  `CREATE TABLE IF NOT EXISTS key_package_takes (
    owner TEXT NOT NULL,
    taker TEXT NOT NULL,
    hour INTEGER NOT NULL,
    taken INTEGER NOT NULL,
    PRIMARY KEY (owner, taker)
  )`,
  // A member's loan of a mailbox. guest_key and token_hash are set when the guest uses the pass.
  `CREATE TABLE IF NOT EXISTS guests (
    pass_hash TEXT PRIMARY KEY,
    member_key TEXT NOT NULL,
    expires_at INTEGER NOT NULL,
    guest_key TEXT,
    token_hash TEXT
  )`,
  "CREATE INDEX IF NOT EXISTS guests_by_guest ON guests (guest_key)",
  // Signed admin decisions, in order; seq counts from 0. See records.ts.
  `CREATE TABLE IF NOT EXISTS admin_records (
    seq INTEGER PRIMARY KEY,
    action TEXT NOT NULL,
    subject TEXT NOT NULL,
    signer TEXT NOT NULL,
    data TEXT NOT NULL DEFAULT '',
    signature TEXT NOT NULL
  )`,
  "CREATE TABLE IF NOT EXISTS files (id TEXT PRIMARY KEY, created_at INTEGER NOT NULL)",
  // Who stored a file and how big it is, for the quotas; apart from files so old data needs no migration.
  "CREATE TABLE IF NOT EXISTS file_owners (file_id TEXT PRIMARY KEY, owner TEXT NOT NULL, size INTEGER NOT NULL)",
  "CREATE INDEX IF NOT EXISTS file_owners_by_owner ON file_owners (owner)",
  `CREATE TABLE IF NOT EXISTS file_chunks (
    file_id TEXT NOT NULL,
    seq INTEGER NOT NULL,
    data BLOB NOT NULL,
    PRIMARY KEY (file_id, seq)
  )`
];
function createTables(sql) {
  for (const statement of STATEMENTS) {
    sql.exec(statement);
  }
}
__name(createTables, "createTables");

// src/community/owner.ts
var RECOVERY_HASH = "recovery_hash";
function count(sql, where) {
  return sql.exec(`SELECT count(*) AS total FROM members WHERE ${where}`).one().total;
}
__name(count, "count");
function summarize(sql) {
  return {
    members: count(sql, "role IN ('member', 'admin')"),
    admins: count(sql, "role = 'admin'"),
    waiting: count(sql, "role = 'pending'")
  };
}
__name(summarize, "summarize");
async function issueRecovery(sql) {
  const code = randomToken(16);
  const hash = toBase64Url(await sha256(new TextEncoder().encode(code)));
  sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", RECOVERY_HASH, hash);
  return code;
}
__name(issueRecovery, "issueRecovery");
var DELETED_MARK = "deleted";
async function wipe(state) {
  for (const socket of state.getWebSockets()) {
    socket.close(1e3, "community removed");
  }
  await state.storage.deleteAlarm();
  await state.storage.deleteAll();
  createTables(state.storage.sql);
  state.storage.sql.exec("INSERT INTO meta (name, value) VALUES (?, '1')", DELETED_MARK);
}
__name(wipe, "wipe");

// src/community/records.ts
var ACTIONS2 = ["approve", "remove", "make-admin", "remove-admin", "bootstrap", "add-backup"];
var DATA_MAX_CHARS = 8192;
var SIGNATURE_PATTERN = /^[\w-]{86}$/;
var COMMUNITY_IN_PATH = /^\/c\/([\w-]{22})/;
function recordText(communityId, record) {
  return `chirkut-admin-record
${communityId}
${record.seq}
${record.action}
${record.subject}
${record.signer}
${record.data}`;
}
__name(recordText, "recordText");
function listRecords(sql) {
  return sql.exec("SELECT seq, action, subject, signer, data, signature FROM admin_records ORDER BY seq").toArray();
}
__name(listRecords, "listRecords");
function nextSeq(sql) {
  return sql.exec("SELECT count(*) AS total FROM admin_records").one().total;
}
__name(nextSeq, "nextSeq");
function wholeNumber(value) {
  if (typeof value !== "number" || !Number.isInteger(value) || value < 0) {
    throw new HttpError(400, "record seq must be a whole number");
  }
  return value;
}
__name(wholeNumber, "wholeNumber");
function knownAction(value) {
  if (typeof value !== "string" || !ACTIONS2.includes(value)) {
    throw new HttpError(400, `record action must be one of ${ACTIONS2.join(", ")}`);
  }
  return value;
}
__name(knownAction, "knownAction");
function dataText(value) {
  if (value === void 0) return "";
  if (typeof value !== "string" || value.length > DATA_MAX_CHARS) {
    throw new HttpError(400, `record data must be text of at most ${DATA_MAX_CHARS} characters`);
  }
  return value;
}
__name(dataText, "dataText");
function signatureText(value) {
  if (typeof value !== "string" || !SIGNATURE_PATTERN.test(value)) {
    throw new HttpError(400, "record signature must be 64 bytes as base64url");
  }
  return value;
}
__name(signatureText, "signatureText");
function parseRecord(value) {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new HttpError(400, "record must be a JSON object");
  }
  const fields = value;
  return {
    seq: wholeNumber(fields.seq),
    action: knownAction(fields.action),
    subject: keyField(fields, "subject"),
    signer: keyField(fields, "signer"),
    data: dataText(fields.data),
    signature: signatureText(fields.signature)
  };
}
__name(parseRecord, "parseRecord");
var ORIGIN_ID = "origin_id";
function signedCommunityId(call) {
  const stored2 = call.sql.exec("SELECT value FROM meta WHERE name = ?", ORIGIN_ID).toArray()[0]?.value;
  return stored2 ?? COMMUNITY_IN_PATH.exec(new URL(call.request.url).pathname)?.[1] ?? "";
}
__name(signedCommunityId, "signedCommunityId");
async function signatureHolds(call, record, communityId = signedCommunityId(call)) {
  try {
    const key = await crypto.subtle.importKey("raw", fromBase64Url(record.signer), "Ed25519", false, ["verify"]);
    const text = new TextEncoder().encode(recordText(communityId, record));
    return await crypto.subtle.verify("Ed25519", key, fromBase64Url(record.signature), text);
  } catch {
    return false;
  }
}
__name(signatureHolds, "signatureHolds");
async function checkedRecord(call, member, value) {
  const record = parseRecord(value);
  if (record.signer !== member.publicKey) {
    throw new HttpError(400, "the record must be signed by the member who asks");
  }
  if (!await signatureHolds(call, record)) {
    throw new HttpError(400, "the record signature does not match");
  }
  return record;
}
__name(checkedRecord, "checkedRecord");
async function readRecord(call, member, action, subject) {
  if (call.body.length === 0) return null;
  const sent = parseObject(call.body).record;
  if (sent === void 0) return null;
  const record = await checkedRecord(call, member, sent);
  if (record.action !== action || record.subject !== subject) {
    throw new HttpError(400, "the record does not describe this decision");
  }
  return record;
}
__name(readRecord, "readRecord");
function keepRecord(sql, record) {
  if (record === null) return;
  if (record.seq !== nextSeq(sql)) {
    throw new HttpError(409, "another decision came first: ask again");
  }
  sql.exec(
    "INSERT INTO admin_records (seq, action, subject, signer, data, signature) VALUES (?, ?, ?, ?, ?, ?)",
    record.seq,
    record.action,
    record.subject,
    record.signer,
    record.data,
    record.signature
  );
}
__name(keepRecord, "keepRecord");
function founderOf(sql) {
  return sql.exec("SELECT signer FROM admin_records WHERE seq = 0").toArray()[0]?.signer ?? null;
}
__name(founderOf, "founderOf");
function requireFounder(sql, member) {
  const founder = founderOf(sql);
  if (founder !== null && founder !== member.publicKey) {
    throw new HttpError(403, "only the founder can do this");
  }
}
__name(requireFounder, "requireFounder");
function refuseFounderChange(sql, member, target) {
  if (target === founderOf(sql) && member.publicKey !== target) {
    throw new HttpError(403, "only the founder can remove or demote the founder");
  }
}
__name(refuseFounderChange, "refuseFounderChange");

// src/community/deletion.ts
var DELETES_AT = "deletes_at";
var DELETED_BY = "deleted_by";
var COMMUNITY_ID2 = "community_id";
var NOTICE_MS = 7 * 24 * 60 * 60 * 1e3;
function stored(sql, name) {
  return sql.exec("SELECT value FROM meta WHERE name = ?", name).toArray()[0]?.value;
}
__name(stored, "stored");
function store(sql, name, value) {
  sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", name, value);
}
__name(store, "store");
function plannedDeletion(sql) {
  const at = stored(sql, DELETES_AT);
  return at === void 0 ? null : { at: Number(at), by: stored(sql, DELETED_BY) };
}
__name(plannedDeletion, "plannedDeletion");
function keepCommunity(sql) {
  sql.exec("DELETE FROM meta WHERE name IN (?, ?)", DELETES_AT, DELETED_BY);
}
__name(keepCommunity, "keepCommunity");
function losesNothing(sql, request) {
  if (summarize(sql).members <= 1) return true;
  const backup = sql.exec("SELECT data FROM admin_records WHERE action = 'add-backup' ORDER BY seq DESC LIMIT 1").toArray()[0]?.data;
  if (backup === `${request.origin}/c/${request.id}`) return false;
  return backup !== void 0 || stored(sql, ORIGIN_ID) !== void 0;
}
__name(losesNothing, "losesNothing");
async function deleteCommunity(state, env) {
  const id = stored(state.storage.sql, COMMUNITY_ID2);
  await env.SETUP.getByName("setup").forget(id);
  await wipe(state);
}
__name(deleteCommunity, "deleteCommunity");
async function wakeMembers(sql, env) {
  const rows = sql.exec("SELECT push_address FROM members WHERE role != 'pending' AND push_address IS NOT NULL").toArray();
  await Promise.all(rows.map((row) => wake(env, row.push_address, false)));
}
__name(wakeMembers, "wakeMembers");
async function requestDeletion(state, env, request) {
  const sql = state.storage.sql;
  store(sql, COMMUNITY_ID2, request.id);
  if (losesNothing(sql, request)) {
    await deleteCommunity(state, env);
    return { deleted: true };
  }
  const planned = plannedDeletion(sql);
  if (planned !== null) return { deletesAt: planned.at };
  const deletesAt = Date.now() + NOTICE_MS;
  store(sql, DELETES_AT, String(deletesAt));
  const role = request.by === void 0 ? null : roleOf(sql, request.by);
  if (role === "admin" || role === "member") {
    store(sql, DELETED_BY, request.by);
  }
  await alarmBy(state, deletesAt);
  await wakeMembers(sql, env);
  return { deletesAt };
}
__name(requestDeletion, "requestDeletion");

// src/community/logo.ts
var LOGO = `<svg class="logo" viewBox="0 0 875 909" aria-hidden="true"><g transform="matrix(1 0 0 -1 0 909)">
<path fill="#03918D" d="M434 904 c-14 -23 -37 -41 -68 -53 -42 -17 -72 -40 -86 -65 -17 -30 -16 -72 0 -106 3 -6 3 -7 3 -11 -1 -2 -1 -10 -1 -16 l1 -11 -4 2 c-2 0 -7 1 -11 2 -4 1 -11 3 -17 6 -51 24 -114 9 -148 -35 -10 -14 -17 -26 -27 -53 -18 -45 -37 -73 -62 -88 -17 -10 -16 -9 -5 -18 28 -26 41 -48 58 -97 17 -51 39 -77 81 -94 23 -9 60 -13 86 -9 4 1 14 1 23 2 12 1 17 1 21 3 7 3 7 3 7 -3 0 -4 -1 -7 -3 -11 -19 -34 -25 -73 -16 -103 12 -37 36 -59 88 -80 43 -17 63 -32 78 -58 6 -10 7 -10 12 -1 16 28 33 40 86 62 39 17 61 35 75 63 16 32 12 80 -10 116 -5 8 -6 19 -1 17 5 -3 15 -5 24 -5 5 0 14 -1 20 -1 37 -6 71 -1 102 13 34 17 53 43 69 91 15 46 29 69 57 93 12 11 12 9 -5 20 -23 15 -42 41 -57 76 -19 48 -28 64 -44 79 -38 35 -94 43 -139 20 -4 -2 -10 -4 -13 -5 -4 -1 -9 -2 -11 -3 -4 -1 -4 -1 -3 4 1 6 1 18 0 22 -1 3 -1 4 1 8 17 30 19 74 5 104 -14 30 -33 44 -90 71 -36 16 -50 27 -65 49 -6 9 -7 10 -11 3z M186 783 c-39 -11 -51 -58 -22 -86 10 -9 20 -13 44 -18 24 -4 35 -8 51 -17 13 -7 14 -7 10 7 -1 4 -4 16 -6 26 -9 46 -14 62 -28 75 -13 13 -32 18 -49 13z M667 783 c-28 -6 -41 -28 -52 -84 -2 -8 -4 -20 -6 -27 -4 -16 -3 -18 3 -13 14 9 34 17 59 21 24 4 35 9 45 19 34 38 0 96 -49 84z M264 249 c-12 -6 -32 -10 -55 -11 -27 -2 -34 -3 -45 -10 -45 -30 -17 -103 34 -89 24 6 34 19 53 64 4 11 11 26 14 33 8 17 8 17 -1 13z M607 250 c-1 0 1 -5 4 -11 2 -6 8 -20 13 -32 18 -43 25 -54 43 -64 49 -26 92 38 53 78 -10 11 -23 15 -52 17 -23 1 -43 6 -59 12 -1 1 -2 1 -2 0z"/>
<path fill="#FDE504" d="M430 851 c-15 -6 -21 -25 -14 -46 2 -5 5 -14 8 -22 3 -7 7 -19 9 -25 5 -14 6 -14 10 0 2 5 7 17 10 27 9 22 11 31 11 40 -1 19 -18 31 -34 26z M370 807 c-22 -5 -26 -33 -6 -41 2 -1 8 -2 14 -3 16 -3 28 -8 38 -16 7 -5 7 -3 4 9 -9 33 -32 55 -50 51z M495 807 c-16 -6 -30 -25 -38 -50 -4 -13 -3 -15 5 -9 11 7 23 13 37 15 14 2 22 7 25 14 8 17 -11 35 -29 30z M186 783 c-39 -11 -51 -58 -22 -86 10 -9 20 -13 44 -18 24 -4 35 -8 51 -17 13 -7 14 -7 10 7 -1 4 -4 16 -6 26 -9 46 -14 62 -28 75 -13 13 -32 18 -49 13z M667 783 c-28 -6 -41 -28 -52 -84 -2 -8 -4 -20 -6 -27 -4 -16 -3 -18 3 -13 14 9 34 17 59 21 24 4 35 9 45 19 34 38 0 96 -49 84z M430 734 c-18 -3 -34 -15 -42 -31 l-4 -8 -2 3 c-2 2 -6 6 -10 8 -39 27 -89 0 -89 -50 l0 -14 -4 2 c-56 19 -103 -42 -68 -89 l5 -5 -7 -2 c-45 -11 -58 -67 -22 -94 l5 -3 -8 -8 c-31 -31 -17 -85 25 -93 12 -2 11 -2 8 -6 -18 -24 -12 -60 13 -76 13 -8 34 -11 48 -5 3 1 6 2 6 2 1 0 1 -4 1 -8 -1 -52 58 -79 94 -43 l6 6 3 -7 c20 -42 80 -42 100 -1 l4 8 4 -4 c34 -39 95 -13 95 39 0 11 0 11 3 10 13 -7 34 -7 49 1 27 14 35 50 17 76 -4 6 -4 7 2 7 44 3 63 61 30 94 l-8 8 4 3 c39 26 23 88 -23 95 l-5 0 3 3 c40 46 -12 115 -68 90 -2 0 -2 0 -2 2 2 4 2 20 1 27 -12 44 -63 61 -95 30 l-7 -6 -2 5 c-8 23 -35 38 -60 34z M114 542 c-12 -5 -17 -19 -11 -32 7 -14 26 -28 49 -35 11 -3 12 -2 6 6 -6 9 -11 19 -14 33 -5 26 -15 35 -30 28z M747 541 c-6 -3 -11 -12 -12 -23 -2 -14 -9 -30 -16 -39 -4 -4 -3 -6 1 -5 29 6 55 26 57 44 2 17 -15 30 -30 23z M75 485 c-28 -7 -30 -39 -4 -49 11 -4 20 -3 48 8 9 3 22 8 29 10 9 2 14 4 14 5 0 2 -1 2 -20 8 -8 2 -20 7 -27 10 -20 8 -31 10 -40 8z M781 483 c-4 -1 -13 -4 -21 -8 -14 -5 -29 -10 -39 -13 -8 -2 -6 -4 8 -8 6 -2 19 -6 29 -10 38 -14 53 -13 62 5 12 23 -12 42 -39 34z M151 443 c-42 -14 -62 -42 -43 -61 15 -16 31 -7 36 20 3 15 7 25 15 36 6 9 5 10 -8 5z M716 445 c-1 -1 1 -4 3 -6 7 -9 12 -21 15 -38 5 -24 21 -33 35 -20 20 19 -2 50 -43 62 -9 3 -10 3 -10 2z M264 249 c-12 -6 -32 -10 -55 -11 -27 -2 -34 -3 -45 -10 -45 -30 -17 -103 34 -89 24 6 34 19 53 64 4 11 11 26 14 33 8 17 8 17 -1 13z M607 250 c-1 0 1 -5 4 -11 2 -6 8 -20 13 -32 18 -43 25 -54 43 -64 49 -26 92 38 53 78 -10 11 -23 15 -52 17 -23 1 -43 6 -59 12 -1 1 -2 1 -2 0z M415 170 c-9 -7 -21 -11 -38 -14 -25 -5 -34 -24 -20 -38 21 -21 52 2 64 46 3 11 2 12 -6 6z M455 172 c-3 -8 13 -40 25 -52 19 -17 46 -10 46 12 0 14 -6 19 -27 24 -18 4 -26 7 -36 14 -7 4 -7 4 -8 2z M434 160 c-2 -6 -7 -20 -11 -31 -11 -30 -12 -40 -8 -51 7 -20 32 -24 44 -7 8 13 8 25 -4 55 -3 8 -7 21 -10 29 -6 18 -7 19 -11 5z"/>
<path fill="#FB046B" d="M187 783 c-39 -9 -52 -56 -24 -85 10 -10 21 -14 48 -19 21 -4 35 -9 51 -18 10 -6 10 -5 7 8 -1 4 -4 17 -6 28 -7 37 -12 50 -19 62 -13 20 -35 30 -57 24z M667 783 c-15 -3 -28 -14 -36 -29 -7 -14 -10 -23 -20 -75 -2 -10 -4 -18 -5 -19 -1 -3 3 -3 8 0 15 10 30 15 55 20 30 5 39 9 50 24 29 38 -6 91 -52 79z M412 669 c-134 -16 -222 -159 -175 -285 61 -165 280 -190 378 -43 99 148 -26 350 -203 328z m-41 -69 c8 -4 14 -12 28 -36 20 -35 19 -39 -8 -60 -21 -15 -21 -15 -11 -33 14 -28 45 -59 72 -74 12 -6 13 -6 22 6 30 36 36 37 74 8 38 -29 42 -49 13 -80 -28 -31 -64 -33 -115 -7 -99 49 -177 175 -147 234 15 31 51 52 72 42z M264 249 c-13 -6 -31 -10 -56 -11 -21 -1 -29 -3 -39 -7 -54 -27 -22 -111 34 -91 20 8 32 23 49 67 4 8 10 22 13 29 7 16 7 16 -1 13z M607 250 c-1 0 0 -4 2 -8 4 -9 8 -17 17 -39 17 -42 28 -56 50 -64 45 -15 79 45 45 81 -11 12 -23 16 -53 18 -23 1 -40 5 -56 11 -3 1 -5 2 -5 1z"/>
</g></svg>`;

// src/community/link-page.ts
var DOWNLOAD = "https://github.com/shourovrm/chirkut/releases/latest/download";
var OPEN_IN_APP = `
const kind = ["contact", "guest"].find((name) => location.hash.startsWith("#" + name + "=")) ?? "invite";
document.getElementById(kind).hidden = false;
const targets = { invite: "chirkut://join?link=", contact: "chirkut://contact?link=", guest: "chirkut://guest?link=" };
document.getElementById("open").href = targets[kind] + encodeURIComponent(location.href);`;
function linkPage(communityName2) {
  const name = escapeHtml(communityName2);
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
__name(linkPage, "linkPage");

// src/community/name.ts
function communityName(sql) {
  return sql.exec("SELECT value FROM meta WHERE name = 'name'").one().value;
}
__name(communityName, "communityName");
async function renameCommunity(call, member) {
  requireFounder(call.sql, member);
  const name = textField(parseObject(call.body), "name", NAME_MAX_CHARS);
  const id = new URL(call.request.url).pathname.split("/")[2];
  await call.env.SETUP.getByName("setup").rename(id, name);
  call.sql.exec("UPDATE meta SET value = ? WHERE name = 'name'", name);
  return json({ ok: true });
}
__name(renameCommunity, "renameCommunity");

// src/community/invites.ts
var INVITE_HASH = "invite_hash";
var INVITE_SEPARATOR = ":";
function describeCommunity(call) {
  const name = communityName(call.sql);
  if (call.request.headers.get("Sec-Fetch-Mode") === "navigate") {
    return linkPage(name);
  }
  return json({ name, inviteRequired: true, community: signedCommunityId(call) });
}
__name(describeCommunity, "describeCommunity");
function oneOf(value, name, allowed) {
  if (typeof value !== "number" || !allowed.includes(value)) {
    throw new HttpError(400, `${name} must be one of ${allowed.join(", ")}`);
  }
  return value;
}
__name(oneOf, "oneOf");
function inviteTerms(body) {
  if (body.length === 0) return { seconds: INVITE_DEFAULT_SECONDS, uses: 1 };
  const { expiresInSeconds, uses = 1 } = parseObject(body);
  return {
    seconds: oneOf(expiresInSeconds, "expiresInSeconds", INVITE_LIFETIMES_SECONDS),
    uses: oneOf(uses, "uses", INVITE_USES)
  };
}
__name(inviteTerms, "inviteTerms");
function storeInvite(sql, invite) {
  const value = [invite.hash, invite.expiresAt, invite.usesLeft].join(INVITE_SEPARATOR);
  sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", INVITE_HASH, value);
}
__name(storeInvite, "storeInvite");
async function createInvite(call) {
  const terms = inviteTerms(call.body);
  const expiresAt = Date.now() + terms.seconds * 1e3;
  const code = randomToken(16);
  const hash = toBase64Url(await sha256(new TextEncoder().encode(code)));
  storeInvite(call.sql, { hash, expiresAt, usesLeft: terms.uses });
  return json({ inviteCode: code, expiresAt, uses: terms.uses }, 201);
}
__name(createInvite, "createInvite");
function storedValue(sql, name) {
  return sql.exec("SELECT value FROM meta WHERE name = ?", name).toArray()[0]?.value;
}
__name(storedValue, "storedValue");
async function recoveryOpens(sql, codeHash) {
  const hash = storedValue(sql, RECOVERY_HASH);
  return hash !== void 0 && await sameSecret(hash, codeHash);
}
__name(recoveryOpens, "recoveryOpens");
function inviteOpenedBy(sql, codeHash) {
  const [hash, expiresAt, usesLeft = "1"] = (storedValue(sql, INVITE_HASH) ?? "").split(INVITE_SEPARATOR);
  if (hash !== codeHash || !(Date.now() < Number(expiresAt))) return null;
  return { hash, expiresAt: Number(expiresAt), usesLeft: Number(usesLeft) };
}
__name(inviteOpenedBy, "inviteOpenedBy");
function useInvite(sql, invite) {
  if (invite.usesLeft > 1) {
    storeInvite(sql, { ...invite, usesLeft: invite.usesLeft - 1 });
  } else {
    sql.exec("DELETE FROM meta WHERE name = ?", INVITE_HASH);
  }
}
__name(useInvite, "useInvite");
async function join(call) {
  const body = parseObject(call.body);
  const code = textField(body, "inviteCode", 64);
  const memberKey = keyField(body, "memberKey");
  const profile = base64urlField(body, "profile", PROFILE_MAX_CHARS);
  const codeHash = toBase64Url(await sha256(new TextEncoder().encode(code)));
  const recovering = await recoveryOpens(call.sql, codeHash);
  const invite = inviteOpenedBy(call.sql, codeHash);
  if (!recovering && !invite) {
    throw new HttpError(403, "the invite code is wrong, already used or expired");
  }
  if (roleOf(call.sql, memberKey) !== null) {
    throw new HttpError(409, "that key is already a member or waiting");
  }
  const role = invite ? "pending" : "admin";
  call.sql.exec("INSERT INTO members (public_key, role, profile) VALUES (?, ?, ?)", memberKey, role, profile);
  if (invite) {
    useInvite(call.sql, invite);
    return json({ status: "waiting" }, 202);
  }
  call.sql.exec("DELETE FROM meta WHERE name = ?", RECOVERY_HASH);
  return json({ status: "admin" }, 201);
}
__name(join, "join");

// src/community/backup.ts
var BACKUP_REQUEST = "backup_request";
var BACKUP_APPROVED = "backup_approved";
var ADDRESS_PATTERN = /^https:\/\/[^/\s#?]+\/c\/[\w-]{22}$/;
var INVITE_VALUE_PATTERN = /^[\w-]{43}:\d+(:\d+)?$/;
var KEY_PATTERN2 = /^[\w-]{43}$/;
var MIRROR_MAX_BYTES = 1024 * 1024;
function storedValue2(sql, name) {
  return sql.exec("SELECT value FROM meta WHERE name = ?", name).toArray()[0]?.value;
}
__name(storedValue2, "storedValue");
function countAdmins(sql) {
  return sql.exec("SELECT count(*) AS total FROM members WHERE role = 'admin'").one().total;
}
__name(countAdmins, "countAdmins");
function pendingBackup(sql) {
  const stored2 = storedValue2(sql, BACKUP_REQUEST);
  return stored2 === void 0 ? null : JSON.parse(stored2);
}
__name(pendingBackup, "pendingBackup");
function decideBackup(sql, approve) {
  const request = pendingBackup(sql);
  if (request === null) {
    throw new HttpError(404, "no backup waits for an answer");
  }
  sql.exec("DELETE FROM meta WHERE name = ?", BACKUP_REQUEST);
  if (approve) {
    sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", BACKUP_APPROVED, request.address);
  }
}
__name(decideBackup, "decideBackup");
function requestBackup(call, member) {
  const address = parseObject(call.body).address;
  if (typeof address !== "string" || !ADDRESS_PATTERN.test(address)) {
    throw new HttpError(400, "address must be https://host/c/{community}");
  }
  const ending = plannedDeletion(call.sql) !== null;
  if (!ending && countAdmins(call.sql) < 2 || nextSeq(call.sql) === 0) {
    throw new HttpError(409, "a backup needs at least two admins and the signed records");
  }
  if (ending) {
    call.sql.exec("DELETE FROM meta WHERE name = ?", BACKUP_REQUEST);
    call.sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", BACKUP_APPROVED, address);
    return json({ status: "approved" }, 202);
  }
  const request = { address, by: member.publicKey };
  call.sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", BACKUP_REQUEST, JSON.stringify(request));
  call.sql.exec("DELETE FROM meta WHERE name = ?", BACKUP_APPROVED);
  return json({ status: "waiting" }, 202);
}
__name(requestBackup, "requestBackup");
function backupStatus(call) {
  const approved = storedValue2(call.sql, BACKUP_APPROVED);
  if (approved !== void 0) return json({ status: "approved", address: approved });
  const request = pendingBackup(call.sql);
  return request === null ? json({ status: "none" }) : json({ status: "waiting", address: request.address });
}
__name(backupStatus, "backupStatus");
function keyList(text) {
  const keys = text === "" ? [] : text.split(",");
  if (!keys.every((key) => KEY_PATTERN2.test(key))) {
    throw new HttpError(400, "bootstrap data must list keys");
  }
  return keys;
}
__name(keyList, "keyList");
function checkGenesis(call, record) {
  if (nextSeq(call.sql) !== 0 || countAdmins(call.sql) !== 1) {
    throw new HttpError(409, "the first record is only taken from a community with one admin and no records");
  }
  if (record.seq !== 0 || record.subject !== record.signer) {
    throw new HttpError(400, "the first record must make its signer an admin");
  }
}
__name(checkGenesis, "checkGenesis");
function checkBootstrap(call, record) {
  if (nextSeq(call.sql) !== 0) {
    throw new HttpError(409, "the community has records already");
  }
  const [admins, members, ...extra] = record.data.split("|");
  if (record.seq !== 0 || record.subject !== record.signer || members === void 0 || extra.length > 0) {
    throw new HttpError(400, "a bootstrap record is number 0, for its signer, and lists admins and members");
  }
  if (!keyList(admins).includes(record.signer)) {
    throw new HttpError(400, "a bootstrap record must list its signer among the admins");
  }
  keyList(members);
}
__name(checkBootstrap, "checkBootstrap");
function checkBackup(call, record) {
  if (record.subject !== record.signer) {
    throw new HttpError(400, "a backup record is for its signer");
  }
  if (record.data !== storedValue2(call.sql, BACKUP_APPROVED)) {
    throw new HttpError(403, "the owner of this server has not approved that backup");
  }
}
__name(checkBackup, "checkBackup");
async function addRecord(call, member) {
  const record = await checkedRecord(call, member, parseObject(call.body).record);
  if (record.action === "make-admin") {
    checkGenesis(call, record);
  } else if (record.action === "bootstrap") {
    checkBootstrap(call, record);
  } else if (record.action === "add-backup") {
    checkBackup(call, record);
  } else {
    throw new HttpError(400, "this record is sent with the decision it belongs to");
  }
  keepRecord(call.sql, record);
  if (record.action === "add-backup") {
    call.sql.exec("DELETE FROM meta WHERE name = ?", BACKUP_APPROVED);
  }
  return json({ ok: true }, 201);
}
__name(addRecord, "addRecord");
function mirroredMember(item) {
  const fields = typeof item === "object" && item !== null ? item : {};
  if (fields.role !== "admin" && fields.role !== "member") {
    throw new HttpError(400, "a role is admin or member");
  }
  return { key: keyField(fields, "key"), role: fields.role, profile: base64urlValue(fields.profile, "profile", PROFILE_MAX_CHARS) };
}
__name(mirroredMember, "mirroredMember");
function mirroredMembers(value) {
  if (!Array.isArray(value) || value.length === 0) {
    throw new HttpError(400, "members must be a list");
  }
  return value.map(mirroredMember);
}
__name(mirroredMembers, "mirroredMembers");
async function newMirroredRecords(call, value, communityId) {
  if (!Array.isArray(value)) {
    throw new HttpError(400, "records must be a list");
  }
  const records = value.map(parseRecord);
  const held = call.sql.exec("SELECT signature FROM admin_records ORDER BY seq").toArray();
  if (records.length < held.length) {
    throw new HttpError(409, "the records are fewer than the ones held here");
  }
  for (const [seq, record] of records.entries()) {
    const continues = record.seq === seq && (seq >= held.length || held[seq].signature === record.signature);
    if (!continues || !await signatureHolds(call, record, communityId)) {
      throw new HttpError(409, "the records do not continue the ones held here");
    }
  }
  return records.slice(held.length);
}
__name(newMirroredRecords, "newMirroredRecords");
function replaceMembers(call, members) {
  for (const listed2 of members) {
    call.sql.exec(
      "INSERT INTO members (public_key, role, profile) VALUES (?, ?, ?) ON CONFLICT (public_key) DO UPDATE SET role = excluded.role, profile = excluded.profile",
      listed2.key,
      listed2.role,
      listed2.profile
    );
  }
  const kept = members.map((listed2) => listed2.key);
  const marks = kept.map(() => "?").join(", ");
  call.sql.exec(`DELETE FROM messages WHERE recipient NOT IN (${marks})`, ...kept);
  call.sql.exec(`DELETE FROM members WHERE public_key NOT IN (${marks})`, ...kept);
}
__name(replaceMembers, "replaceMembers");
function originalId(call, sent) {
  if (typeof sent !== "string" || !/^[\w-]{22}$/.test(sent)) {
    throw new HttpError(400, "community must be the 22 character community id");
  }
  if (signedCommunityId(call) !== sent && nextSeq(call.sql) > 0) {
    throw new HttpError(409, "this server holds another community under that address");
  }
  return sent;
}
__name(originalId, "originalId");
async function mirror(call, member) {
  const body = parseObject(call.body);
  const members = mirroredMembers(body.members);
  const communityId = originalId(call, body.community);
  const added = await newMirroredRecords(call, body.records, communityId);
  const invite = body.invite;
  if (invite !== void 0 && (typeof invite !== "string" || !INVITE_VALUE_PATTERN.test(invite))) {
    throw new HttpError(400, "invite is not an invite value");
  }
  if (!members.some((listed2) => listed2.key === member.publicKey && listed2.role === "admin")) {
    throw new HttpError(409, "the list must keep the admin who sends it");
  }
  call.state.storage.transactionSync(() => {
    call.sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", ORIGIN_ID, communityId);
    replaceMembers(call, members);
    added.forEach((record) => keepRecord(call.sql, record));
    if (invite !== void 0) {
      call.sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", INVITE_HASH, invite);
    }
  });
  return json({ ok: true });
}
__name(mirror, "mirror");

// src/community/members.ts
function roleOf(sql, publicKey) {
  const rows = sql.exec("SELECT role FROM members WHERE public_key = ?", publicKey).toArray();
  return rows[0]?.role ?? null;
}
__name(roleOf, "roleOf");
function countAdmins2(sql) {
  return sql.exec("SELECT count(*) AS total FROM members WHERE role = 'admin'").one().total;
}
__name(countAdmins2, "countAdmins");
function requireAnotherAdmin(sql) {
  if (countAdmins2(sql) <= 1) {
    throw new HttpError(409, "a community must keep at least one admin");
  }
}
__name(requireAnotherAdmin, "requireAnotherAdmin");
function listMembers(call, member) {
  const rows = call.sql.exec("SELECT public_key, role, profile FROM members ORDER BY rowid").toArray();
  const members = rows.filter((row) => row.role !== "pending").map((row) => ({ key: row.public_key, role: row.role, profile: row.profile }));
  const records = listRecords(call.sql);
  const name = communityName(call.sql);
  const deletion = plannedDeletion(call.sql) ?? void 0;
  if (member.role !== "admin") {
    return json({ name, members, records, deletion });
  }
  const waiting = rows.filter((row) => row.role === "pending").map((row) => ({ key: row.public_key, profile: row.profile }));
  const copyAskedBy = pendingBackup(call.sql)?.by;
  return json({ name, members, waiting, records, deletion, copyAskedBy });
}
__name(listMembers, "listMembers");
async function approveMember(call, member) {
  const record = await readRecord(call, member, "approve", call.params.key);
  call.state.storage.transactionSync(() => {
    keepRecord(call.sql, record);
    const approved = call.sql.exec("UPDATE members SET role = 'member' WHERE public_key = ? AND role = 'pending' RETURNING public_key", call.params.key).toArray();
    if (approved.length === 0) {
      throw new HttpError(404, "nobody is waiting with that key");
    }
  });
  return json({ ok: true });
}
__name(approveMember, "approveMember");
async function removeMember(call, member) {
  const target = call.params.key;
  if (member.role !== "admin" && member.publicKey !== target) {
    throw new HttpError(403, "only an admin can remove another member");
  }
  refuseFounderChange(call.sql, member, target);
  const record = await readRecord(call, member, "remove", target);
  const role = roleOf(call.sql, target);
  if (role === null) {
    throw new HttpError(404, "no such member");
  }
  if (role === "admin") {
    requireAnotherAdmin(call.sql);
  }
  keepRecord(call.sql, record);
  call.sql.exec("DELETE FROM members WHERE public_key = ?", target);
  call.sql.exec("DELETE FROM messages WHERE recipient = ?", target);
  call.sql.exec("DELETE FROM mailbox_rate WHERE recipient = ?", target);
  call.sql.exec("DELETE FROM key_packages WHERE owner = ?", target);
  call.sql.exec("DELETE FROM last_resort_key_packages WHERE owner = ?", target);
  call.sql.exec("DELETE FROM key_package_takes WHERE owner = ? OR taker = ?", target, target);
  dropGuestsOf(call.sql, target);
  for (const socket of call.state.getWebSockets(target)) {
    socket.close(1e3, "removed");
  }
  return json({ ok: true });
}
__name(removeMember, "removeMember");
async function setRole(call, member) {
  const target = call.params.key;
  const role = parseObject(call.body).role;
  if (role !== "admin" && role !== "member") {
    throw new HttpError(400, "role must be 'admin' or 'member'");
  }
  refuseFounderChange(call.sql, member, target);
  const current = roleOf(call.sql, target);
  if (current !== "admin" && current !== "member") {
    throw new HttpError(404, "no such member");
  }
  if (current === "admin" && role === "member") {
    requireAnotherAdmin(call.sql);
  }
  keepRecord(call.sql, await readRecord(call, member, role === "admin" ? "make-admin" : "remove-admin", target));
  call.sql.exec("UPDATE members SET role = ? WHERE public_key = ?", role, target);
  return json({ ok: true });
}
__name(setRole, "setRole");
function updateMe(call, member) {
  const body = parseObject(call.body);
  const changes = ["profile", "deliveryTokenHash", "pushAddress"].filter((name) => name in body);
  if (changes.length === 0) {
    throw new HttpError(400, "send at least one of profile, deliveryTokenHash, pushAddress");
  }
  const profile = "profile" in body ? base64urlField(body, "profile", PROFILE_MAX_CHARS) : null;
  const tokenHash = "deliveryTokenHash" in body ? keyField(body, "deliveryTokenHash") : null;
  const pushAddress = "pushAddress" in body ? textField(body, "pushAddress", PUSH_ADDRESS_MAX_CHARS) : null;
  if (profile !== null) {
    call.sql.exec("UPDATE members SET profile = ? WHERE public_key = ?", profile, member.publicKey);
  }
  if (tokenHash !== null) {
    call.sql.exec("UPDATE members SET token_hash = ? WHERE public_key = ?", tokenHash, member.publicKey);
  }
  if (pushAddress !== null) {
    call.sql.exec("UPDATE members SET push_address = ? WHERE public_key = ?", pushAddress, member.publicKey);
  }
  return json({ ok: true });
}
__name(updateMe, "updateMe");

// src/community/auth.ts
var AUTHORIZATION_PATTERN = /^Chirkut ([\w-]{43})\.(\d{1,12})\.([\w-]{86})$/;
async function verifySignature(request, body) {
  const header = request.headers.get("Authorization");
  if (!header) {
    throw new HttpError(401, "Authorization header is missing");
  }
  const parts = AUTHORIZATION_PATTERN.exec(header);
  if (!parts) {
    throw new HttpError(401, "Authorization header is malformed");
  }
  const [, publicKey, seconds, signature] = parts;
  if (Math.abs(Date.now() / 1e3 - Number(seconds)) > CLOCK_SKEW_SECONDS) {
    throw new HttpError(401, `request time is more than ${CLOCK_SKEW_SECONDS} seconds from the server clock`);
  }
  const bodyHash = toBase64Url(await sha256(body));
  const signed2 = new TextEncoder().encode(`${request.method}
${new URL(request.url).pathname}
${seconds}
${bodyHash}`);
  let valid;
  try {
    const key = await crypto.subtle.importKey("raw", fromBase64Url(publicKey), "Ed25519", false, ["verify"]);
    valid = await crypto.subtle.verify("Ed25519", key, fromBase64Url(signature), signed2);
  } catch {
    valid = false;
  }
  if (!valid) {
    throw new HttpError(401, "signature does not match");
  }
  return publicKey;
}
__name(verifySignature, "verifySignature");
async function signedMember(call) {
  const publicKey = await verifySignature(call.request, call.body);
  const role = roleOf(call.sql, publicKey);
  if (role !== "admin" && role !== "member") {
    throw new HttpError(403, "not a member of this community");
  }
  return { publicKey, role };
}
__name(signedMember, "signedMember");
async function signedGuest(call) {
  const publicKey = await verifySignature(call.request, call.body);
  const guest = guestOf(call.sql, publicKey);
  if (!guest) {
    throw new HttpError(403, "no guest pass for this key, or it has ended");
  }
  return guest;
}
__name(signedGuest, "signedGuest");
function requireAdmin(member) {
  if (member.role !== "admin") {
    throw new HttpError(403, "only an admin can do this");
  }
}
__name(requireAdmin, "requireAdmin");
async function holdsDeliveryToken(call, memberKey) {
  const token = call.request.headers.get("Delivery-Token");
  if (!token || !/^[\w-]{43}$/.test(token)) {
    return false;
  }
  const rows = call.sql.exec("SELECT token_hash FROM members WHERE public_key = ? AND role != 'pending'", memberKey).toArray();
  const stored2 = rows[0]?.token_hash ?? guestTokenHash(call.sql, memberKey);
  if (!stored2) {
    return false;
  }
  return toBase64Url(await sha256(fromBase64Url(token))) === stored2;
}
__name(holdsDeliveryToken, "holdsDeliveryToken");

// src/community/files.ts
function storedBytes(sql, where, ...values) {
  return sql.exec(`SELECT coalesce(sum(size), 0) AS total FROM file_owners ${where}`, ...values).one().total;
}
__name(storedBytes, "storedBytes");
function requireRoomForFile(call, member) {
  const size = call.body.length;
  if (storedBytes(call.sql, "WHERE owner = ?", member.publicKey) + size > FILES_PER_MEMBER_MAX_BYTES) {
    throw new HttpError(413, "you have stored as many files as you may keep; they are deleted after 30 days");
  }
  if (storedBytes(call.sql, "") + size > FILES_PER_COMMUNITY_MAX_BYTES) {
    throw new HttpError(413, "the community has no room for more files until older ones are deleted");
  }
}
__name(requireRoomForFile, "requireRoomForFile");
async function uploadFile(call, member) {
  if (call.body.length === 0) {
    throw new HttpError(400, "file is empty");
  }
  requireRoomForFile(call, member);
  const id = randomToken(16);
  call.sql.exec("INSERT INTO files (id, created_at) VALUES (?, ?)", id, Date.now());
  call.sql.exec("INSERT INTO file_owners (file_id, owner, size) VALUES (?, ?, ?)", id, member.publicKey, call.body.length);
  for (let start = 0, seq = 0; start < call.body.length; start += FILE_CHUNK_BYTES, seq++) {
    const chunk = call.body.slice(start, start + FILE_CHUNK_BYTES);
    call.sql.exec("INSERT INTO file_chunks (file_id, seq, data) VALUES (?, ?, ?)", id, seq, chunk.buffer);
  }
  await scheduleCleanup(call.state);
  return json({ id }, 201);
}
__name(uploadFile, "uploadFile");
function downloadFile(call) {
  const id = call.params.id;
  if (call.sql.exec("SELECT 1 FROM files WHERE id = ?", id).toArray().length === 0) {
    throw new HttpError(404, "no such file");
  }
  const chunks = call.sql.exec("SELECT data FROM file_chunks WHERE file_id = ? ORDER BY seq", id).toArray().map((row) => new Uint8Array(row.data));
  const file = new Uint8Array(chunks.reduce((total, chunk) => total + chunk.length, 0));
  let offset = 0;
  for (const chunk of chunks) {
    file.set(chunk, offset);
    offset += chunk.length;
  }
  return new Response(file, { headers: { "Content-Type": "application/octet-stream", "Cache-Control": "no-store" } });
}
__name(downloadFile, "downloadFile");

// src/community/key-packages.ts
function parseOrdinaryPackages(body) {
  if (!("keyPackages" in body)) {
    return [];
  }
  const list = body.keyPackages;
  if (!Array.isArray(list) || list.length === 0 || list.length > KEY_PACKAGES_MAX_STORED) {
    throw new HttpError(400, `keyPackages must be a list of 1 to ${KEY_PACKAGES_MAX_STORED} items`);
  }
  return list.map((item) => base64urlValue(item, "keyPackages item", KEY_PACKAGE_MAX_CHARS));
}
__name(parseOrdinaryPackages, "parseOrdinaryPackages");
function uploadKeyPackages(call, member) {
  const body = parseObject(call.body);
  const packages = parseOrdinaryPackages(body);
  const lastResort = "lastResort" in body ? base64urlValue(body.lastResort, "lastResort", KEY_PACKAGE_MAX_CHARS) : null;
  if (packages.length === 0 && lastResort === null) {
    throw new HttpError(400, "send keyPackages, lastResort or both");
  }
  const stored2 = call.sql.exec("SELECT count(*) AS total FROM key_packages WHERE owner = ?", member.publicKey).one().total;
  if (stored2 + packages.length > KEY_PACKAGES_MAX_STORED) {
    throw new HttpError(409, `at most ${KEY_PACKAGES_MAX_STORED} key packages can be stored`);
  }
  for (const data of packages) {
    call.sql.exec("INSERT INTO key_packages (owner, data) VALUES (?, ?)", member.publicKey, data);
  }
  if (lastResort !== null) {
    call.sql.exec("INSERT OR REPLACE INTO last_resort_key_packages (owner, data) VALUES (?, ?)", member.publicKey, lastResort);
  }
  return json({ stored: stored2 + packages.length }, 201);
}
__name(uploadKeyPackages, "uploadKeyPackages");
function countTake(call, owner, taker) {
  const hour = Math.floor(Date.now() / 36e5);
  const { taken } = call.sql.exec(
    `INSERT INTO key_package_takes (owner, taker, hour, taken) VALUES (?, ?, ?, 1)
       ON CONFLICT (owner, taker) DO UPDATE SET
         taken = CASE WHEN hour = excluded.hour THEN taken + 1 ELSE 1 END,
         hour = excluded.hour
       RETURNING taken`,
    owner,
    taker,
    hour
  ).one();
  if (taken > KEY_PACKAGE_TAKES_PER_HOUR) {
    throw new HttpError(429, `at most ${KEY_PACKAGE_TAKES_PER_HOUR} key packages can be taken from one member in an hour`);
  }
}
__name(countTake, "countTake");
async function identifyTaker(call, owner) {
  if (call.request.headers.has("Authorization")) {
    const member = await signedMember(call);
    if (roleOf(call.sql, owner) === null) {
      throw new HttpError(404, "no such member");
    }
    return member.publicKey;
  }
  if (!await holdsDeliveryToken(call, owner)) {
    throw new HttpError(403, "sign the request as a member or send the delivery token");
  }
  return "token";
}
__name(identifyTaker, "identifyTaker");
async function takeKeyPackage(call) {
  const owner = call.params.key;
  countTake(call, owner, await identifyTaker(call, owner));
  return json({ keyPackage: takeOne(call.sql, owner) });
}
__name(takeKeyPackage, "takeKeyPackage");
function takeMemberKeyPackage(call, guest) {
  countTake(call, guest.memberKey, guest.publicKey);
  return json({ keyPackage: takeOne(call.sql, guest.memberKey) });
}
__name(takeMemberKeyPackage, "takeMemberKeyPackage");
function takeOne(sql, owner) {
  const taken = sql.exec("DELETE FROM key_packages WHERE id = (SELECT min(id) FROM key_packages WHERE owner = ?) RETURNING data", owner).toArray();
  if (taken.length > 0) {
    return taken[0].data;
  }
  const lastResort = sql.exec("SELECT data FROM last_resort_key_packages WHERE owner = ?", owner).toArray();
  if (lastResort.length === 0) {
    throw new HttpError(404, "no key package is left");
  }
  return lastResort[0].data;
}
__name(takeOne, "takeOne");

// src/community/live.ts
var QUIET_AFTER_MS = 25e3;
function openLive(call, member) {
  if (call.request.headers.get("Upgrade") !== "websocket") {
    throw new HttpError(426, "this address speaks WebSocket only");
  }
  const { 0: client, 1: server } = new WebSocketPair();
  call.state.acceptWebSocket(server, [member.publicKey]);
  server.serializeAttachment(Date.now());
  return new Response(null, { status: 101, webSocket: client });
}
__name(openLive, "openLive");
function isListening(state, socket) {
  const openedAt = socket.deserializeAttachment();
  const pingedAt = state.getWebSocketAutoResponseTimestamp(socket)?.getTime();
  return Date.now() - (pingedAt ?? openedAt ?? 0) < QUIET_AFTER_MS;
}
__name(isListening, "isListening");

// src/community/mailbox.ts
function countAgainstRateLimit(sql, recipient) {
  const minute = Math.floor(Date.now() / 6e4);
  const { sent } = sql.exec(
    `INSERT INTO mailbox_rate (recipient, minute, sent) VALUES (?, ?, 1)
       ON CONFLICT (recipient) DO UPDATE SET
         sent = CASE WHEN minute = excluded.minute THEN sent + 1 ELSE 1 END,
         minute = excluded.minute
       RETURNING sent`,
    recipient,
    minute
  ).one();
  if (sent > MAILBOX_MESSAGES_PER_MINUTE) {
    throw new HttpError(429, `a mailbox accepts at most ${MAILBOX_MESSAGES_PER_MINUTE} messages a minute`);
  }
}
__name(countAgainstRateLimit, "countAgainstRateLimit");
function countMessages(sql, where, ...values) {
  return sql.exec(`SELECT count(*) AS total FROM messages ${where}`, ...values).one().total;
}
__name(countMessages, "countMessages");
function requireRoomInMailbox(sql, recipient) {
  if (countMessages(sql, "WHERE recipient = ?", recipient) >= MAILBOX_MAX_MESSAGES) {
    throw new HttpError(429, "this mailbox is full until its owner collects the messages");
  }
  if (countMessages(sql, "") >= MAILBOX_COMMUNITY_MAX_MESSAGES) {
    throw new HttpError(429, "the community's mailboxes are full until messages are collected");
  }
}
__name(requireRoomInMailbox, "requireRoomInMailbox");
function pushAddressOf(sql, recipient) {
  const rows = sql.exec("SELECT push_address FROM members WHERE public_key = ?", recipient).toArray();
  return rows[0]?.push_address ?? null;
}
__name(pushAddressOf, "pushAddressOf");
async function deliver(call) {
  const recipient = call.params.key;
  if (!await holdsDeliveryToken(call, recipient)) {
    throw new HttpError(403, "delivery token is missing or wrong");
  }
  return await storeMessage(call, recipient);
}
__name(deliver, "deliver");
async function deliverFromGuest(call, guest) {
  return await storeMessage(call, guest.memberKey);
}
__name(deliverFromGuest, "deliverFromGuest");
async function storeMessage(call, recipient) {
  const body = parseObject(call.body);
  const message = bytesField(body, "message", MESSAGE_MAX_BYTES);
  const wakesRecipient = optionalFlag(body, "wake") ?? true;
  const urgent = optionalFlag(body, "urgent") ?? false;
  requireRoomInMailbox(call.sql, recipient);
  countAgainstRateLimit(call.sql, recipient);
  const receivedAt = Date.now();
  const { id } = call.sql.exec("INSERT INTO messages (recipient, body, received_at) VALUES (?, ?, ?) RETURNING id", recipient, message.buffer, receivedAt).one();
  await scheduleCleanup(call.state);
  const sockets = call.state.getWebSockets(recipient);
  if (sockets.length > 0) {
    const notice = JSON.stringify({ id, message: toBase64Url(message), receivedAt });
    for (const socket of sockets) {
      socket.send(notice);
    }
  }
  const listening = sockets.some((socket) => isListening(call.state, socket));
  if (!wakesRecipient || listening && !urgent) {
    return json({ id }, 201);
  }
  const pushAddress = pushAddressOf(call.sql, recipient);
  if (pushAddress) {
    await wake(call.env, pushAddress, urgent);
  }
  return json({ id }, 201);
}
__name(storeMessage, "storeMessage");
function listMessages(call, owner) {
  const rows = call.sql.exec(
    "SELECT id, body, received_at FROM messages WHERE recipient = ? ORDER BY id LIMIT ?",
    owner.publicKey,
    MAILBOX_PAGE_SIZE
  ).toArray();
  const messages = rows.map((row) => ({ id: row.id, message: toBase64Url(new Uint8Array(row.body)), receivedAt: row.received_at }));
  return json({ messages });
}
__name(listMessages, "listMessages");
function acknowledge(call, owner) {
  const ids = parseObject(call.body).ids;
  if (!Array.isArray(ids) || ids.length === 0 || ids.length > ACK_MAX_IDS || !ids.every(Number.isSafeInteger)) {
    throw new HttpError(400, `ids must be a list of 1 to ${ACK_MAX_IDS} message ids`);
  }
  let deleted = 0;
  for (const id of ids) {
    deleted += call.sql.exec("DELETE FROM messages WHERE recipient = ? AND id = ? RETURNING id", owner.publicKey, id).toArray().length;
  }
  return json({ deleted });
}
__name(acknowledge, "acknowledge");

// src/community/turn.ts
var STUN_ONLY = { iceServers: [{ urls: ["stun:stun.cloudflare.com:3478"] }] };
async function callServers(env) {
  if (!env.TURN_KEY_ID || !env.TURN_KEY_API_TOKEN) {
    return json(STUN_ONLY);
  }
  const url = `https://rtc.live.cloudflare.com/v1/turn/keys/${encodeURIComponent(env.TURN_KEY_ID)}/credentials/generate-ice-servers`;
  const response = await fetch(url, {
    method: "POST",
    headers: { Authorization: `Bearer ${env.TURN_KEY_API_TOKEN}`, "Content-Type": "application/json" },
    body: JSON.stringify({ ttl: TURN_TTL_SECONDS })
  });
  if (!response.ok) {
    throw new HttpError(502, `the TURN service answered ${response.status}`);
  }
  const answer = await response.json();
  if (!Array.isArray(answer.iceServers)) {
    throw new HttpError(502, "the TURN service sent an unexpected answer");
  }
  return json({ iceServers: answer.iceServers });
}
__name(callServers, "callServers");

// src/community/routes.ts
var KEY = "(?<key>[\\w-]{43})";
function open(method, path, handler, maxBody = JSON_BODY_MAX_BYTES) {
  return { method, path: new RegExp(`^${path}$`), who: "anyone", handler, maxBody };
}
__name(open, "open");
function signed({ method, path, who, handler, maxBody = JSON_BODY_MAX_BYTES }) {
  return { method, path: new RegExp(`^${path}$`), who, handler, maxBody };
}
__name(signed, "signed");
function guestRoute(method, path, handler, maxBody = JSON_BODY_MAX_BYTES) {
  return { method, path: new RegExp(`^${path}$`), who: "guest", handler, maxBody };
}
__name(guestRoute, "guestRoute");
var routes = [
  open("GET", "/", describeCommunity),
  signed({ method: "PUT", path: "/name", who: "admin", handler: renameCommunity }),
  signed({ method: "POST", path: "/invites", who: "admin", handler: createInvite }),
  open("POST", "/join", join),
  signed({ method: "GET", path: "/members", who: "member", handler: listMembers }),
  signed({ method: "POST", path: `/members/${KEY}/approve`, who: "admin", handler: approveMember }),
  signed({ method: "POST", path: `/members/${KEY}/remove`, who: "member", handler: removeMember }),
  signed({ method: "POST", path: `/members/${KEY}/role`, who: "admin", handler: setRole }),
  signed({ method: "POST", path: "/records", who: "admin", handler: addRecord }),
  signed({ method: "POST", path: "/backup-requests", who: "admin", handler: requestBackup }),
  signed({ method: "GET", path: "/backup", who: "member", handler: backupStatus }),
  signed({ method: "POST", path: "/mirror", who: "admin", handler: mirror, maxBody: MIRROR_MAX_BYTES }),
  signed({ method: "PUT", path: "/me", who: "member", handler: updateMe }),
  signed({ method: "POST", path: "/key-packages", who: "member", handler: uploadKeyPackages }),
  open("POST", `/members/${KEY}/key-package`, takeKeyPackage),
  open("POST", `/mailboxes/${KEY}`, deliver, MESSAGE_REQUEST_MAX_BYTES),
  signed({ method: "GET", path: "/mailbox", who: "member", handler: listMessages }),
  signed({ method: "POST", path: "/mailbox/ack", who: "member", handler: acknowledge }),
  signed({ method: "GET", path: "/live", who: "member", handler: openLive }),
  signed({ method: "POST", path: "/files", who: "member", handler: uploadFile, maxBody: FILE_MAX_BYTES }),
  open("GET", "/files/(?<id>[\\w-]{22})", downloadFile),
  signed({ method: "POST", path: "/guests", who: "member", handler: createGuestPass }),
  signed({ method: "GET", path: "/guests", who: "member", handler: listGuestPasses }),
  open("POST", "/guests/redeem", redeemGuestPass),
  signed({ method: "POST", path: `/guests/${KEY}/end`, who: "member", handler: endGuestPass }),
  guestRoute("GET", "/guest/mailbox", listMessages),
  guestRoute("POST", "/guest/mailbox/ack", acknowledge),
  guestRoute("POST", "/guest/messages", deliverFromGuest, MESSAGE_REQUEST_MAX_BYTES),
  guestRoute("POST", "/guest/key-package", takeMemberKeyPackage),
  signed({ method: "GET", path: "/turn", who: "member", handler: /* @__PURE__ */ __name((call) => callServers(call.env), "handler") })
];
function findRoute(method, path) {
  const matching = routes.filter((candidate) => candidate.path.test(path));
  if (matching.length === 0) {
    throw new HttpError(404, "no such address");
  }
  const route2 = matching.find((candidate) => candidate.method === method);
  if (!route2) {
    throw new HttpError(405, "method not allowed here");
  }
  return { route: route2, params: route2.path.exec(path)?.groups ?? {} };
}
__name(findRoute, "findRoute");

// src/community/community.ts
var PATH_PREFIX = /^\/c\/[\w-]{22}/;
var Community = class extends DurableObject {
  static {
    __name(this, "Community");
  }
  constructor(state, env) {
    super(state, env);
    createTables(state.storage.sql);
    state.setWebSocketAutoResponse(new WebSocketRequestResponsePair("ping", "pong"));
  }
  // Called once by the Worker when the setup code is used.
  create(input) {
    const sql = this.ctx.storage.sql;
    if (sql.exec("SELECT 1 FROM meta WHERE name = 'name'").toArray().length > 0) {
      throw new Error("community already exists");
    }
    this.ctx.storage.transactionSync(() => {
      sql.exec("INSERT INTO meta (name, value) VALUES ('name', ?)", input.name);
      sql.exec("INSERT INTO members (public_key, role, profile) VALUES (?, 'admin', ?)", input.adminKey, input.adminProfile);
    });
  }
  // The owner's page asks for these through the Worker; no phone can reach them.
  summary() {
    return summarize(this.ctx.storage.sql);
  }
  backupRequest() {
    return pendingBackup(this.ctx.storage.sql);
  }
  answerBackup(approve) {
    decideBackup(this.ctx.storage.sql, approve);
  }
  recoveryCode() {
    return issueRecovery(this.ctx.storage.sql);
  }
  // True when this object holds a mirrored copy of a community from another home.
  isCopy() {
    return this.ctx.storage.sql.exec("SELECT 1 FROM meta WHERE name = ?", ORIGIN_ID).toArray().length > 0;
  }
  deletesAt() {
    return plannedDeletion(this.ctx.storage.sql)?.at ?? null;
  }
  requestDeletion(request) {
    return requestDeletion(this.ctx, this.env, request);
  }
  keep() {
    keepCommunity(this.ctx.storage.sql);
  }
  async fetch(request) {
    try {
      return await this.handle(request);
    } catch (error) {
      if (error instanceof HttpError) {
        return errorResponse(error);
      }
      console.error("unhandled error", error instanceof Error ? error.name : "unknown");
      return errorResponse(new HttpError(500, "internal error"));
    }
  }
  async handle(request) {
    const sql = this.ctx.storage.sql;
    if (sql.exec("SELECT 1 FROM meta WHERE name = ?", DELETED_MARK).toArray().length > 0) {
      throw new HttpError(410, "this community was deleted");
    }
    if (sql.exec("SELECT 1 FROM meta WHERE name = 'name'").toArray().length === 0) {
      throw new HttpError(404, "no such community");
    }
    const path = new URL(request.url).pathname.replace(PATH_PREFIX, "") || "/";
    const { route: route2, params } = findRoute(request.method, path);
    const body = await readBody(request, route2.maxBody);
    const call = { request, params, body, sql, state: this.ctx, env: this.env };
    if (route2.who === "anyone") {
      return await route2.handler(call);
    }
    if (route2.who === "guest") {
      return await route2.handler(call, await signedGuest(call));
    }
    const member = await signedMember(call);
    if (route2.who === "admin") {
      requireAdmin(member);
    }
    return await route2.handler(call, member);
  }
  async alarm() {
    const planned = plannedDeletion(this.ctx.storage.sql);
    if (planned !== null && planned.at <= Date.now()) {
      await deleteCommunity(this.ctx, this.env);
      return;
    }
    await runCleanup(this.ctx);
    if (planned !== null) {
      await alarmBy(this.ctx, planned.at);
    }
  }
  webSocketMessage(socket) {
    socket.close(1008, "this channel only sends");
  }
  webSocketClose(socket, code) {
    socket.close(code === 1005 || code === 1006 ? 1e3 : code, "closed");
  }
};

// src/setup/setup.ts
import { DurableObject as DurableObject2 } from "cloudflare:workers";

// src/owner/session.ts
var SESSION_PATTERN = /^(\d{1,15})\.([\w-]{43})$/;
function hmacKey(secret, usages) {
  return crypto.subtle.importKey("raw", secret, { name: "HMAC", hash: "SHA-256" }, false, usages);
}
__name(hmacKey, "hmacKey");
async function signSession(secret, now) {
  const expires = String(now + OWNER_SESSION_MS);
  const signature = await crypto.subtle.sign("HMAC", await hmacKey(secret, ["sign"]), new TextEncoder().encode(expires));
  return `${expires}.${toBase64Url(new Uint8Array(signature))}`;
}
__name(signSession, "signSession");
async function sessionIsValid(secret, session, now) {
  const parts = SESSION_PATTERN.exec(session);
  if (!parts || Number(parts[1]) <= now) {
    return false;
  }
  const key = await hmacKey(secret, ["verify"]);
  return crypto.subtle.verify("HMAC", key, fromBase64Url(parts[2]), new TextEncoder().encode(parts[1]));
}
__name(sessionIsValid, "sessionIsValid");

// src/setup/setup.ts
var SESSION_SECRET = "session_secret";
var ISSUED = "issued:";
var COMMUNITY = "community:";
var FAILURES = "failures:";
var CREATED_DIGITS = 15;
async function hashed(code) {
  return toBase64Url(await sha256(new TextEncoder().encode(code)));
}
__name(hashed, "hashed");
var Setup = class extends DurableObject2 {
  static {
    __name(this, "Setup");
  }
  // A new one-time setup code for the owner. Only its hash is kept. No code is ever shown on a
  // public page: whoever opened the address first could otherwise take the server.
  async issueCode() {
    const code = randomToken(32);
    this.ctx.storage.kv.put(ISSUED + await hashed(code), Date.now() + OWNER_SETUP_CODE_MS);
    return code;
  }
  // True once, for the right code; the code is spent at the same moment.
  async consume(attempt) {
    const issued = ISSUED + await hashed(attempt);
    const kv = this.ctx.storage.kv;
    const expires = kv.get(issued);
    if (expires === void 0) {
      return false;
    }
    kv.delete(issued);
    return expires > Date.now();
  }
  // The key starts with the creation time, so the list comes back oldest first.
  register(id, name) {
    const created = String(Date.now()).padStart(CREATED_DIGITS, "0");
    this.ctx.storage.kv.put(`${COMMUNITY}${created}:${id}`, name);
  }
  rename(id, name) {
    for (const [key] of this.ctx.storage.kv.list({ prefix: COMMUNITY })) {
      if (key.endsWith(`:${id}`)) {
        this.ctx.storage.kv.put(key, name);
      }
    }
  }
  forget(id) {
    for (const [key] of this.ctx.storage.kv.list({ prefix: COMMUNITY })) {
      if (key.endsWith(`:${id}`)) {
        this.ctx.storage.kv.delete(key);
      }
    }
  }
  communities() {
    const found = [];
    for (const [key, name] of this.ctx.storage.kv.list({ prefix: COMMUNITY })) {
      const [created, id] = key.slice(COMMUNITY.length).split(":");
      found.push({ id, name, createdAt: Number(created) });
    }
    return found;
  }
  // Checks the owner code. After too many wrong codes from one address that address is
  // refused for a while, even with the right code.
  async signIn(address, attempt) {
    const kv = this.ctx.storage.kv;
    const now = Date.now();
    const recorded = kv.get(FAILURES + address);
    const failures = recorded && now - recorded.since < OWNER_SIGN_IN_WINDOW_MS ? recorded : { count: 0, since: now };
    if (failures.count >= OWNER_SIGN_IN_FAILURES) {
      return "limited";
    }
    const code = this.env.OWNER_CODE;
    if (code && await sameSecret(code, attempt)) {
      kv.delete(FAILURES + address);
      return "ok";
    }
    kv.put(FAILURES + address, { count: failures.count + 1, since: failures.since });
    return "wrong";
  }
  async startSession() {
    return signSession(this.sessionSecret(), Date.now());
  }
  async isSession(session) {
    return sessionIsValid(this.sessionSecret(), session, Date.now());
  }
  sessionSecret() {
    const kv = this.ctx.storage.kv;
    const existing = kv.get(SESSION_SECRET);
    if (existing) {
      return existing;
    }
    const secret = crypto.getRandomValues(new Uint8Array(32));
    kv.put(SESSION_SECRET, secret);
    return secret;
  }
};

// src/index.ts
var COMMUNITY_PATH = /^\/c\/[\w-]{22}(\/|$)/;
async function showHomePage(_request, env) {
  const communities = await env.SETUP.getByName("setup").communities();
  return homePage(communities.length > 0);
}
__name(showHomePage, "showHomePage");
async function createCommunity(request, env) {
  const body = parseObject(await readBody(request, JSON_BODY_MAX_BYTES));
  const code = textField(body, "code", 64);
  const name = textField(body, "name", NAME_MAX_CHARS);
  const adminKey = keyField(body, "adminKey");
  const adminProfile = base64urlField(body, "profile", PROFILE_MAX_CHARS);
  if (!await env.SETUP.getByName("setup").consume(code)) {
    throw new HttpError(403, "the setup code is wrong or already used");
  }
  const community = randomToken(16);
  await env.COMMUNITY.getByName(community).create({ name, adminKey, adminProfile });
  await env.SETUP.getByName("setup").register(community, name);
  return json({ community }, 201);
}
__name(createCommunity, "createCommunity");
var PAGES = {
  "GET /": showHomePage,
  "POST /setup": createCommunity
};
async function route(request, env) {
  const { pathname } = new URL(request.url);
  const page2 = PAGES[`${request.method} ${pathname}`];
  if (page2) {
    return page2(request, env);
  }
  if (pathname === "/owner" || pathname.startsWith("/owner/")) {
    return handleOwner(request, env);
  }
  if (COMMUNITY_PATH.test(pathname)) {
    return env.COMMUNITY.getByName(pathname.split("/")[2]).fetch(request);
  }
  if (pathname === "/" || pathname === "/setup") {
    throw new HttpError(405, "method not allowed here");
  }
  throw new HttpError(404, "no such address");
}
__name(route, "route");
var index_default = {
  async fetch(request, env) {
    try {
      return await route(request, env);
    } catch (error) {
      if (error instanceof HttpError) {
        return errorResponse(error);
      }
      console.error("unhandled error", error instanceof Error ? error.name : "unknown");
      return errorResponse(new HttpError(500, "internal error"));
    }
  }
};
export {
  Community,
  Setup,
  index_default as default
};
//# sourceMappingURL=index.js.map
