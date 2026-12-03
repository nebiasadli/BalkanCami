/**
 * Runtime configuration.
 *
 * Secrets are read from the Worker environment (Cloudflare dashboard / `wrangler secret put`),
 * never from source, `wrangler.jsonc` vars or the Android app. Missing Meta values simply disable
 * the Facebook pipeline; the Worker stays healthy.
 */

export interface Env {
  DB: D1Database;

  FIREBASE_PROJECT_ID?: string;
  FIREBASE_CLIENT_EMAIL?: string;
  FIREBASE_PRIVATE_KEY?: string;

  META_APP_ID?: string;
  META_APP_SECRET?: string;
  META_PAGE_ID?: string;
  META_PAGE_ACCESS_TOKEN?: string;
  META_VERIFY_TOKEN?: string;
  META_GRAPH_API_VERSION?: string;

  FACEBOOK_NOTIFICATIONS_ENABLED?: string;
  NOTIFICATION_DEBUG_TOPICS?: string;
  NOTIFICATION_HISTORY_LIMIT?: string;
  NOTIFICATION_RETENTION_DAYS?: string;
  MAX_STORED_NOTIFICATIONS?: string;
}

export interface AppConfig {
  firebase: {
    projectId: string;
    clientEmail: string;
    privateKey: string;
    configured: boolean;
  };
  meta: {
    appId: string;
    appSecret: string;
    pageId: string;
    pageAccessToken: string;
    verifyToken: string;
    graphVersion: string;
    configured: boolean;
  };
  notificationsEnabled: boolean;
  debugTopics: boolean;
  historyLimit: number;
  retentionDays: number;
  maxStoredNotifications: number;
}

export const FCM_SCOPE = 'https://www.googleapis.com/auth/firebase.messaging';
export const TOKEN_ENDPOINT = 'https://oauth2.googleapis.com/token';
export const DEFAULT_GRAPH_VERSION = 'v27.0';

/**
 * Normalizes the service-account private key.
 *
 * Cloudflare secrets can contain either real newlines or the literal two-character sequence `\n`;
 * both forms are accepted. The PEM markers are validated without ever logging the key.
 */
export function normalizePrivateKey(raw: string | undefined): string {
  if (!raw) return '';
  let key = raw.trim();
  // Unwrap an optional JSON string wrapper and literal newlines.
  if ((key.startsWith('"') && key.endsWith('"')) || (key.startsWith("'") && key.endsWith("'"))) {
    key = key.slice(1, -1);
  }
  key = key.replace(/\\n/g, '\n').replace(/\r\n/g, '\n');
  if (!key.includes('-----BEGIN PRIVATE KEY-----')) return '';
  if (!key.includes('-----END PRIVATE KEY-----')) return '';
  return key;
}

export function readConfig(env: Env): AppConfig {
  const privateKey = normalizePrivateKey(env.FIREBASE_PRIVATE_KEY);
  const projectId = (env.FIREBASE_PROJECT_ID ?? '').trim();
  const clientEmail = (env.FIREBASE_CLIENT_EMAIL ?? '').trim();

  const appId = (env.META_APP_ID ?? '').trim();
  const appSecret = (env.META_APP_SECRET ?? '').trim();
  const pageId = (env.META_PAGE_ID ?? '').trim();
  const pageAccessToken = (env.META_PAGE_ACCESS_TOKEN ?? '').trim();
  const verifyToken = (env.META_VERIFY_TOKEN ?? '').trim();

  const firebaseConfigured = Boolean(projectId && clientEmail && privateKey);
  const metaConfigured = Boolean(appId && appSecret && pageId && pageAccessToken && verifyToken);

  return {
    firebase: {
      projectId,
      clientEmail,
      privateKey,
      configured: firebaseConfigured,
    },
    meta: {
      appId,
      appSecret,
      pageId,
      pageAccessToken,
      verifyToken,
      graphVersion: (env.META_GRAPH_API_VERSION ?? DEFAULT_GRAPH_VERSION).trim(),
      configured: metaConfigured,
    },
    // Notifications are enabled only when the flag, Meta credentials *and* Firebase credentials
    // are all present; a half-configured Worker can never claim the pipeline is live.
    notificationsEnabled:
      (env.FACEBOOK_NOTIFICATIONS_ENABLED ?? 'false').toLowerCase() === 'true' &&
      metaConfigured &&
      firebaseConfigured,
    debugTopics: (env.NOTIFICATION_DEBUG_TOPICS ?? 'false').toLowerCase() === 'true',
    historyLimit: toInt(env.NOTIFICATION_HISTORY_LIMIT, 50, 1, 200),
    retentionDays: toInt(env.NOTIFICATION_RETENTION_DAYS, 90, 1, 365),
    maxStoredNotifications: toInt(env.MAX_STORED_NOTIFICATIONS, 500, 1, 2000),
  };
}

function toInt(raw: string | undefined, fallback: number, min: number, max: number): number {
  const parsed = Number.parseInt(raw ?? '', 10);
  if (!Number.isFinite(parsed)) return fallback;
  return Math.min(max, Math.max(min, parsed));
}

/** Safe diagnostics: booleans only, never secret values. */
export function describeConfig(config: AppConfig): Record<string, unknown> {
  return {
    firebaseConfigured: config.firebase.configured,
    metaConfigured: config.meta.configured,
    facebookNotificationsEnabled: config.notificationsEnabled,
    debugTopics: config.debugTopics,
    historyLimit: config.historyLimit,
    retentionDays: config.retentionDays,
    maxStoredNotifications: config.maxStoredNotifications,
  };
}
