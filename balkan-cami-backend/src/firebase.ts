/**
 * Firebase Cloud Messaging HTTP v1 client.
 *
 * OAuth 2.0 access tokens are minted with a service-account JWT (RS256, Web Crypto) and cached
 * until shortly before they expire. No Legacy server key, no Node-only dependency and no Firebase
 * Cloud Function is involved.
 */

import { AppConfig, FCM_SCOPE, TOKEN_ENDPOINT } from './config';
import { sanitizeError } from './security';

export interface PushPayload {
  eventId: string;
  type: 'post' | 'live';
  title: string;
  message: string;
  permalink: string | null;
  thumbnailUrl: string | null;
  liveStatus: string | null;
  publishedAt: string;
}

export interface SendResult {
  ok: boolean;
  retryable: boolean;
  status: number | null;
  error: string | null;
}

interface CachedToken {
  token: string;
  expiresAt: number;
}

const tokenCache = new Map<string, CachedToken>();
const encoder = new TextEncoder();

function base64Url(bytes: Uint8Array | ArrayBuffer): string {
  const view = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  let binary = '';
  for (const byte of view) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function pemToArrayBuffer(pem: string): ArrayBuffer {
  const body = pem
    .replace(/-----BEGIN PRIVATE KEY-----/g, '')
    .replace(/-----END PRIVATE KEY-----/g, '')
    .replace(/\s+/g, '');
  const binary = atob(body);
  const bytes = new Uint8Array(binary.length);
  for (let index = 0; index < binary.length; index += 1) bytes[index] = binary.charCodeAt(index);
  return bytes.buffer;
}

async function createSignedJwt(config: AppConfig, nowSeconds: number): Promise<string> {
  const header = { alg: 'RS256', typ: 'JWT' };
  const claims = {
    iss: config.firebase.clientEmail,
    scope: FCM_SCOPE,
    aud: TOKEN_ENDPOINT,
    iat: nowSeconds,
    exp: nowSeconds + 3600,
  };
  const unsigned = `${base64Url(encoder.encode(JSON.stringify(header)))}.${base64Url(
    encoder.encode(JSON.stringify(claims)),
  )}`;
  const key = await crypto.subtle.importKey(
    'pkcs8',
    pemToArrayBuffer(config.firebase.privateKey),
    { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' },
    false,
    ['sign'],
  );
  const signature = await crypto.subtle.sign(
    'RSASSA-PKCS1-v1_5',
    key,
    encoder.encode(unsigned),
  );
  return `${unsigned}.${base64Url(signature)}`;
}

/** Returns a cached access token, refreshing it at most once an hour (or 5 min before expiry). */
export async function getAccessToken(
  config: AppConfig,
  fetchImpl: typeof fetch = fetch,
): Promise<string> {
  const cacheKey = `${config.firebase.projectId}:${config.firebase.clientEmail}`;
  const cached = tokenCache.get(cacheKey);
  const now = Math.floor(Date.now() / 1000);
  if (cached && cached.expiresAt > now + 300) return cached.token;

  const assertion = await createSignedJwt(config, now);
  const response = await fetchImpl(TOKEN_ENDPOINT, {
    method: 'POST',
    headers: { 'content-type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer',
      assertion,
    }).toString(),
  });

  if (!response.ok) {
    throw new Error(`OAuth token request failed (${response.status})`);
  }
  const json = (await response.json()) as { access_token?: string; expires_in?: number };
  if (!json.access_token) throw new Error('OAuth response contained no access token');

  const token: CachedToken = {
    token: json.access_token,
    expiresAt: now + (json.expires_in ?? 3600),
  };
  tokenCache.set(cacheKey, token);
  return token.token;
}

/** Clears the token cache (used by tests and after a permanent authorization error). */
export function resetTokenCache(): void {
  tokenCache.clear();
}

/**
 * Sends one data-only message to a topic.
 *
 * Data-only is deliberate: the Android client localizes the title, applies the user's mosque
 * sound/vibration preferences, de-duplicates by event id and stores the item in Room.
 */
export async function sendToTopic(
  config: AppConfig,
  topic: string,
  payload: PushPayload,
  fetchImpl: typeof fetch = fetch,
): Promise<SendResult> {
  if (!config.firebase.configured) {
    return { ok: false, retryable: false, status: null, error: 'firebase_not_configured' };
  }
  try {
    // A cached OAuth token can expire or be revoked between runs; the send is retried once with a
    // fresh token, because that specific failure is recoverable.
    let result = await sendOnce(config, topic, payload, fetchImpl);
    if (!result.send.ok && result.reason === 'auth') {
      resetTokenCache();
      result = await sendOnce(config, topic, payload, fetchImpl);
    }
    return result.send;
  } catch (error) {
    return {
      ok: false,
      retryable: true,
      status: null,
      error: sanitizeError(error),
    };
  }
}

interface SendAttempt {
  send: SendResult;
  reason: 'ok' | 'auth' | 'permanent' | 'retryable' | 'network';
}

/**
 * One FCM request plus an honest classification of its failure.
 *
 *  - 401/403: authorization problem, worth exactly one retry with a new token;
 *  - 400/404: malformed message or unknown topic, permanent;
 *  - 408/429/5xx and network errors: transient, retried with backoff by the queue;
 *  - every other 4xx: permanent, so a bad configuration cannot loop forever.
 */
async function sendOnce(
  config: AppConfig,
  topic: string,
  payload: PushPayload,
  fetchImpl: typeof fetch,
): Promise<SendAttempt> {
  const token = await getAccessToken(config, fetchImpl);
  const url = `https://fcm.googleapis.com/v1/projects/${config.firebase.projectId}/messages:send`;
  const message = {
    message: {
      topic,
      data: {
        event_id: payload.eventId,
        notification_type: payload.type,
        title: payload.title,
        message: payload.message,
        verified_url: payload.permalink ?? '',
        thumbnail_url: payload.thumbnailUrl ?? '',
        live_status: payload.liveStatus ?? '',
        created_at: payload.publishedAt,
      },
      android: {
        priority: payload.type === 'live' ? 'HIGH' : 'NORMAL',
        ttl: payload.type === 'live' ? '300s' : '86400s',
      },
    },
  };
  const response = await fetchImpl(url, {
    method: 'POST',
    headers: {
      authorization: `Bearer ${token}`,
      'content-type': 'application/json',
    },
    body: JSON.stringify(message),
  });

  if (response.ok) {
    return { send: { ok: true, retryable: false, status: response.status, error: null }, reason: 'ok' };
  }

  const body = await response.text().catch(() => '');
  const status = response.status;
  const classification = classifyFcmStatus(status);
  if (classification.auth) {
    tokenCache.clear();
    return {
      send: { ok: false, retryable: true, status, error: sanitizeError(body || 'FCM auth error') },
      reason: 'auth',
    };
  }
  return {
    send: {
      ok: false,
      retryable: classification.retryable,
      status,
      error: sanitizeError(body || `FCM error ${status}`),
    },
    reason: classification.retryable ? 'retryable' : 'permanent',
  };
}

/**
 * Maps an FCM HTTP status to the queue's retry policy.
 *
 * 401/403 mean the OAuth token was rejected: one token refresh retry. 408/429/5xx are transient.
 * Everything else (400 malformed message, 404 unknown topic, other 4xx) is permanent, so a bad
 * configuration cannot be retried forever.
 */
export function classifyFcmStatus(status: number): {
  retryable: boolean;
  auth: boolean;
  permanent: boolean;
} {
  if (status === 401 || status === 403) return { retryable: true, auth: true, permanent: false };
  if (status === 408 || status === 429 || status >= 500) {
    return { retryable: true, auth: false, permanent: false };
  }
  return { retryable: false, auth: false, permanent: true };
}
