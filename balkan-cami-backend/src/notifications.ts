/**
 * Notification dispatch.
 *
 * The D1 row is claimed before sending, so at most one invocation sends a given notification.
 * FCM's "at most once per topic message" semantics are respected: a failed send is retried with
 * backoff and the Android client also de-duplicates by event id.
 */

import type { AppConfig, Env } from './config';
import {
  claimNotification,
  dueNotifications,
  markNotificationFailed,
  markNotificationSent,
  markNotificationSkipped,
  recordDeliveryAttempt,
  type NotificationRow,
} from './database';
import { sendToTopic, type SendResult } from './firebase';

export const PRODUCTION_TOPICS = {
  post: 'balkan_cami_facebook_posts',
  live: 'balkan_cami_facebook_live',
} as const;

export const DEBUG_TOPICS = {
  post: 'balkan_cami_debug_posts',
  live: 'balkan_cami_debug_live',
} as const;

export function topicFor(type: 'post' | 'live', debug = false): string {
  return (debug ? DEBUG_TOPICS : PRODUCTION_TOPICS)[type];
}

export type DispatchOutcome = 'sent' | 'retry' | 'skipped' | 'not-enabled' | 'busy';

/** Sends one stored notification, honouring the claim/attempt bookkeeping. */
export async function dispatchNotification(
  config: AppConfig,
  db: D1Database,
  row: NotificationRow,
  fetchImpl: typeof fetch = fetch,
): Promise<DispatchOutcome> {
  if (!config.notificationsEnabled) return 'not-enabled';

  const claimed = await claimNotification(db, row.id);
  if (!claimed) return 'busy';

  const type: 'post' | 'live' = row.notification_type === 'live' ? 'live' : 'post';
  const payload = {
    eventId: row.id,
    type,
    title: row.title,
    message: row.message,
    permalink: row.permalink,
    thumbnailUrl: row.thumbnail_url,
    liveStatus: row.live_status,
    publishedAt: row.published_at,
  };
  const result: SendResult = await sendToTopic(
    config,
    // Production and debug installs subscribe to separate topics; the debug switch only changes
    // the topic, never the payload shape or the credentials.
    topicFor(type, config.debugTopics),
    payload,
    fetchImpl,
  );
  const attempt = (row.delivery_attempts ?? 0) + 1;

  if (result.ok) {
    await markNotificationSent(db, row.id);
    await recordDeliveryAttempt(db, row.id, 'sent', result.status, null);
    return 'sent';
  }

  if (result.retryable && attempt < MAX_ATTEMPTS) {
    await markNotificationFailed(db, row.id, result.error ?? 'unknown', true, attempt);
    await recordDeliveryAttempt(db, row.id, 'retry', result.status, result.error);
    return 'retry';
  }

  await markNotificationFailed(db, row.id, result.error ?? 'unknown', false, attempt);
  await recordDeliveryAttempt(db, row.id, 'skipped', result.status, result.error);
  return 'skipped';
}

const MAX_ATTEMPTS = 5;

/**
 * Retries the due queue. Called from the webhook `waitUntil` and from the scheduled handler for
 * deliveries that failed while the isolate was shutting down.
 */
export async function dispatchDue(
  env: Env,
  config: AppConfig,
  limit = 20,
  fetchImpl: typeof fetch = fetch,
): Promise<Record<DispatchOutcome | 'count', number>> {
  const summary: Record<string, number> = {
    count: 0,
    sent: 0,
    retry: 0,
    skipped: 0,
    'not-enabled': 0,
    busy: 0,
  };
  if (!config.notificationsEnabled) return summary;

  const rows = await dueNotifications(env.DB, limit);
  for (const row of rows) {
    summary.count += 1;
    try {
      const outcome = await dispatchNotification(config, env.DB, row, fetchImpl);
      summary[outcome] = (summary[outcome] ?? 0) + 1;
    } catch {
      // Never let one row break the whole batch; it stays due for the next run.
      summary.skipped += 1;
    }
  }
  return summary;
}

/** Skips a stored notification because the Meta configuration is not ready yet. */
export async function skipWithoutConfig(
  db: D1Database,
  row: NotificationRow,
): Promise<void> {
  await markNotificationSkipped(db, row.id, 'meta_or_firebase_not_configured');
}
