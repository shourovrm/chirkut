export const CLOCK_SKEW_SECONDS = 60;
export const JSON_BODY_MAX_BYTES = 64 * 1024;

export const MESSAGE_MAX_BYTES = 256 * 1024;
// A message travels as base64url inside JSON, which is 4/3 as long.
export const MESSAGE_REQUEST_MAX_BYTES = Math.ceil((MESSAGE_MAX_BYTES * 4) / 3) + 1024;
export const MAILBOX_MESSAGES_PER_MINUTE = 120;
export const MAILBOX_PAGE_SIZE = 50;
export const ACK_MAX_IDS = 100;
// The sender of a mailbox message is sealed, so the server cannot count per sender: a flood
// can only fill the mailbox it is aimed at, and the whole community's mailboxes.
export const MAILBOX_MAX_MESSAGES = 1000;
export const MAILBOX_COMMUNITY_MAX_MESSAGES = 20_000;

export const FILE_MAX_BYTES = 30 * 1024 * 1024;
// Below the 2 MB limit of one SQLite value in a Durable Object.
export const FILE_CHUNK_BYTES = 1024 * 1024;
// Files stay 30 days. Stored bytes of one member, and of the whole community, which together
// with the mailboxes stay below the 10 GB of one Durable Object.
export const FILES_PER_MEMBER_MAX_BYTES = 500 * 1024 * 1024;
export const FILES_PER_COMMUNITY_MAX_BYTES = 4 * 1024 * 1024 * 1024;

export const KEY_PACKAGE_MAX_CHARS = 8192;
export const KEY_PACKAGES_MAX_STORED = 100;
// How often one taker (a member, or whoever holds the delivery token) may take from one
// member. Draining 100 packages would take hours, and the last-resort package keeps the
// member reachable meanwhile.
export const KEY_PACKAGE_TAKES_PER_HOUR = 10;

export const PROFILE_MAX_CHARS = 16 * 1024;
export const NAME_MAX_CHARS = 100;
export const PUSH_ADDRESS_MAX_CHARS = 1024;

export const RETENTION_MS = 30 * 24 * 60 * 60 * 1000;
export const CLEANUP_INTERVAL_MS = 24 * 60 * 60 * 1000;
export const TURN_TTL_SECONDS = 4 * 60 * 60;

// How long an invite can be used: an hour, a day or a week. A day when the app names none.
export const INVITE_LIFETIMES_SECONDS = [60 * 60, 24 * 60 * 60, 7 * 24 * 60 * 60];
export const INVITE_DEFAULT_SECONDS = 24 * 60 * 60;
// How many people can join with one invite: one person, or a group.
export const INVITE_USES = [1, 50];

// How many days a guest pass lasts, and how many one member may have open at once.
export const GUEST_PASS_DAYS = [1, 7, 30];
export const GUEST_PASSES_MAX_OPEN = 20;

export const OWNER_SESSION_MS = 60 * 60 * 1000;
export const OWNER_SIGN_IN_FAILURES = 5;
export const OWNER_SIGN_IN_WINDOW_MS = 15 * 60 * 1000;
// A setup link made by the owner stops working after a day if nobody used it.
export const OWNER_SETUP_CODE_MS = 24 * 60 * 60 * 1000;
