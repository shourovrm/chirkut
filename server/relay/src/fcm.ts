import { getAccessToken, parseServiceAccount } from "./google-token";
import { HttpError } from "./http";

interface FcmErrorBody {
  error?: { details?: { errorCode?: string }[] };
}

async function isUnregistered(response: Response): Promise<boolean> {
  if (response.status !== 404) return false;
  const body = (await response.json().catch(() => ({}))) as FcmErrorBody;
  return body.error?.details?.some((detail) => detail.errorCode === "UNREGISTERED") ?? false;
}

// The message has no data and no notification: the phone only learns that it should fetch its mailbox.
export async function sendWake(accessToken: string, projectId: string, pushAddress: string): Promise<void> {
  const response = await fetch(`https://fcm.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/messages:send`, {
    method: "POST",
    headers: { Authorization: `Bearer ${accessToken}`, "Content-Type": "application/json" },
    body: JSON.stringify({ message: { token: pushAddress, data: {}, android: { priority: "HIGH" } } }),
  });
  if (response.ok) return;
  if (await isUnregistered(response)) throw new HttpError(410, "push address is no longer registered");
  throw new HttpError(502, `push service answered ${response.status}`);
}

/** Wakes one phone with the relay's service account. Throws HttpError like sendWake. */
export async function wakePhone(secret: string | undefined, pushAddress: string): Promise<void> {
  const account = parseServiceAccount(secret);
  const accessToken = await getAccessToken(secret as string, account);
  await sendWake(accessToken, account.project_id, pushAddress);
}
