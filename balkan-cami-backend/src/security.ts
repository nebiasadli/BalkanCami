/**
 * Security helpers: Meta webhook signature verification, constant-time comparison and safe
 * logging. No secret is ever written to a log or an HTTP response.
 */

const encoder = new TextEncoder();

function toHex(buffer: ArrayBuffer): string {
  return Array.from(new Uint8Array(buffer))
    .map((byte) => byte.toString(16).padStart(2, '0'))
    .join('');
}

/** Constant-time string comparison for tokens and signatures. */
export function timingSafeEqual(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let index = 0; index < a.length; index += 1) {
    diff |= a.charCodeAt(index) ^ b.charCodeAt(index);
  }
  return diff === 0;
}

/**
 * Verifies `X-Hub-Signature-256` over the raw request bytes.
 *
 * The bytes that arrived on the wire are signed; re-serialising a parsed object would change
 * whitespace and break the HMAC, so callers pass `Uint8Array` from `request.arrayBuffer()`.
 * Returns false when no secret is configured, so an unsigned request can never be accepted.
 */
export async function verifyMetaSignature(
  rawBody: string | Uint8Array,
  header: string | null,
  appSecret: string,
): Promise<boolean> {
  if (!appSecret || !header) return false;
  const prefix = 'sha256=';
  if (!header.startsWith(prefix)) return false;
  const received = header.slice(prefix.length).trim().toLowerCase();
  if (!/^[0-9a-f]{64}$/.test(received)) return false;

  const key = await crypto.subtle.importKey(
    'raw',
    encoder.encode(appSecret),
    { name: 'HMAC', hash: 'SHA-256' },
    false,
    ['sign'],
  );
  const payload = (typeof rawBody === 'string' ? encoder.encode(rawBody) : rawBody) as unknown as BufferSource;
  const signature = await crypto.subtle.sign('HMAC', key, payload);
  return timingSafeEqual(toHex(signature), received);
}

/** Computes the signature header for tests and local mock requests. */
export async function computeMetaSignature(rawBody: string, appSecret: string): Promise<string> {
  const key = await crypto.subtle.importKey(
    'raw',
    encoder.encode(appSecret),
    { name: 'HMAC', hash: 'SHA-256' },
    false,
    ['sign'],
  );
  const signature = await crypto.subtle.sign('HMAC', key, encoder.encode(rawBody));
  return `sha256=${toHex(signature)}`;
}

/** SHA-256 hex digest, used for the webhook event id. */
export async function sha256Hex(value: string): Promise<string> {
  const digest = await crypto.subtle.digest('SHA-256', encoder.encode(value));
  return toHex(digest);
}

/** True when a value looks like a PEM private key (content is never logged). */
export function looksLikePem(value: string): boolean {
  return value.includes('-----BEGIN') && value.includes('-----END');
}

/** Removes anything that could leak a token from an error message before it is stored. */
export function sanitizeError(error: unknown): string {
  const raw = error instanceof Error ? error.message : String(error);
  return raw
    .replace(/access_token=[^&\s]+/gi, 'access_token=[redacted]')
    .replace(/Bearer\s+[A-Za-z0-9._-]+/gi, 'Bearer [redacted]')
    .replace(/-----BEGIN[\s\S]*?-----END[^-]*-----/g, '[redacted-key]')
    .slice(0, 300);
}
