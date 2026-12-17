export const CLOCK_SKEW_SECONDS = 60;
export const JSON_BODY_MAX_BYTES = 64 * 1024;

export const MESSAGE_MAX_BYTES = 256 * 1024;
// A message travels as base64url inside JSON, which is 4/3 as long.
export const MESSAGE_REQUEST_MAX_BYTES = Math.ceil((MESSAGE_MAX_BYTES * 4) / 3) + 1024;
export const MAILBOX_MESSAGES_PER_MINUTE = 120;
export const MAILBOX_PAGE_SIZE = 50;
export const ACK_MAX_IDS = 100;

export const FILE_MAX_BYTES = 30 * 1024 * 1024;
// Below the 2 MB limit of one SQLite value in a Durable Object.
export const FILE_CHUNK_BYTES = 1024 * 1024;

export const KEY_PACKAGE_MAX_CHARS = 8192;
export const KEY_PACKAGES_MAX_STORED = 100;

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

export const OWNER_SESSION_MS = 60 * 60 * 1000;
export const OWNER_SIGN_IN_FAILURES = 5;
export const OWNER_SIGN_IN_WINDOW_MS = 15 * 60 * 1000;
// A setup link made by the owner stops working after a day if nobody used it.
export const OWNER_SETUP_CODE_MS = 24 * 60 * 60 * 1000;
