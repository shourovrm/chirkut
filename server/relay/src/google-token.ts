import { base64url, base64urlText } from "./base64url";
import { HttpError } from "./http";

const TOKEN_URL = "https://oauth2.googleapis.com/token";
const SCOPE = "https://www.googleapis.com/auth/firebase.messaging";
const REFRESH_MARGIN_MS = 60_000;

export interface ServiceAccount {
  client_email: string;
  private_key: string;
  project_id: string;
}

// One Worker instance keeps one token, so most wake-ups skip the exchange.
// The cache is keyed by the secret text: a new key never reuses an old token.
let cached: { secret: string; token: string; refreshAt: number } | undefined;

export function parseServiceAccount(secret: string | undefined): ServiceAccount {
  if (!secret) throw new HttpError(503, "FCM_SERVICE_ACCOUNT is not set on the relay");
  try {
    const account = JSON.parse(secret);
    for (const field of ["client_email", "private_key", "project_id"]) {
      if (typeof account[field] !== "string") throw new Error(field);
    }
    return account;
  } catch {
    throw new HttpError(503, "FCM_SERVICE_ACCOUNT is not a valid service account key");
  }
}

async function importPrivateKey(pem: string): Promise<CryptoKey> {
  const body = pem.replace(/-----[A-Z ]+-----/g, "").replace(/\s+/g, "");
  const der = Uint8Array.from(atob(body), (char) => char.charCodeAt(0));
  return crypto.subtle.importKey("pkcs8", der, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
}

async function signJwt(account: ServiceAccount, nowSeconds: number): Promise<string> {
  const header = base64urlText(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claims = base64urlText(
    JSON.stringify({
      iss: account.client_email,
      scope: SCOPE,
      aud: TOKEN_URL,
      iat: nowSeconds,
      exp: nowSeconds + 3600,
    }),
  );
  const signingInput = `${header}.${claims}`;
  const key = await importPrivateKey(account.private_key);
  const signature = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(signingInput));
  return `${signingInput}.${base64url(signature)}`;
}

export async function getAccessToken(secret: string, account: ServiceAccount): Promise<string> {
  const now = Date.now();
  if (cached && cached.secret === secret && now < cached.refreshAt) return cached.token;

  const assertion = await signJwt(account, Math.floor(now / 1000));
  const response = await fetch(TOKEN_URL, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion }),
  });
  if (!response.ok) throw new HttpError(502, `Google token endpoint answered ${response.status}`);
  const { access_token, expires_in } = (await response.json()) as { access_token: string; expires_in: number };
  cached = { secret, token: access_token, refreshAt: now + expires_in * 1000 - REFRESH_MARGIN_MS };
  return access_token;
}
