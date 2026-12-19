export const WAKE_BODY_MAX_BYTES = 1024;
// Firebase registration tokens are about 160 characters.
export const PUSH_ADDRESS_MAX_CHARS = 512;
export const REPORT_BODY_MAX_BYTES = 8 * 1024;

export const MINUTE_MS = 60_000;
export const HOUR_MS = 60 * MINUTE_MS;

// The server program ships inside the public app, so the relay cannot hold a secret that
// tells a real community server from anyone else. These limits make a flood cost the
// sender more than the victim. The IP limit is generous because a community server
// sends wake-ups for all its members from one address.
export const WAKES_PER_ADDRESS_PER_HOUR = 60;
export const WAKE_CALLS_PER_IP_PER_MINUTE = 120;
export const REPORTS_PER_IP_PER_HOUR = 30;
