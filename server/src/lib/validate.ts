import { fromBase64Url } from "./bytes";
import { HttpError } from "./http";

const KEY_PATTERN = /^[\w-]{43}$/;
const BASE64URL_PATTERN = /^[\w-]+$/;

export type JsonObject = Record<string, unknown>;

export function parseObject(body: Uint8Array): JsonObject {
  let value: unknown;
  try {
    value = JSON.parse(new TextDecoder("utf-8", { fatal: true, ignoreBOM: false }).decode(body));
  } catch {
    throw new HttpError(400, "body must be JSON");
  }
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new HttpError(400, "body must be a JSON object");
  }
  return value as JsonObject;
}

export function textField(object: JsonObject, name: string, maxChars: number): string {
  const value = object[name];
  if (typeof value !== "string" || value.length === 0 || value.length > maxChars) {
    throw new HttpError(400, `${name} must be text of 1 to ${maxChars} characters`);
  }
  return value;
}

export function optionalFlag(object: JsonObject, name: string): boolean | undefined {
  const value = object[name];
  if (value !== undefined && typeof value !== "boolean") {
    throw new HttpError(400, `${name} must be true or false`);
  }
  return value;
}

export function base64urlValue(value: unknown, name: string, maxChars: number): string {
  if (typeof value !== "string" || value.length === 0 || value.length > maxChars || !BASE64URL_PATTERN.test(value)) {
    throw new HttpError(400, `${name} must be base64url of 1 to ${maxChars} characters`);
  }
  return value;
}

export function base64urlField(object: JsonObject, name: string, maxChars: number): string {
  return base64urlValue(object[name], name, maxChars);
}

// A public key or a SHA-256 hash: 32 bytes, 43 characters of base64url.
export function keyField(object: JsonObject, name: string): string {
  const value = object[name];
  if (typeof value !== "string" || !KEY_PATTERN.test(value)) {
    throw new HttpError(400, `${name} must be 32 bytes as base64url`);
  }
  return value;
}

export function bytesField(object: JsonObject, name: string, maxBytes: number): Uint8Array<ArrayBuffer> {
  const text = base64urlField(object, name, Math.ceil((maxBytes * 4) / 3) + 4);
  let bytes: Uint8Array<ArrayBuffer>;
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
