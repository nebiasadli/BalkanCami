/**
 * D1 persistence.
 *
 * The notification row is the durable queue: a webhook is acknowledged only after its rows are
 * written, and delivery is claimed atomically so two concurrent deliveries cannot send the same
 * notification twice.
 */

import type { FacebookEvent } from './facebook';

export interface NotificationRow {
  id: string;
  event_id: string | null;
  facebook_post_id: string | null;
  facebook_live_video_id: string | null;
  notification_type: 'post' | 'live';
  title: string;
  message: string;
  permalink: string | null;
  thumbnail_url: string | null;
  live_status: string | null;
  created_at: string;
  updated_at: string;
  published_at: string;
  delivery_status: string;
  delivery_attempts: number;
  last_error: string | null;
  next_attempt_at: string | null;
}

export interface WebhookEventRow {
  id: string;
  object: string;
  page_id: string | null;
  event_type: string;
  payload: string;
  received_at: string;
  status: string;
}

export async function insertWebhookEvent(
  db: D1Database,
  row: WebhookEventRow,
): Promise<boolean> {
  const result = await db
    .prepare(
      `INSERT OR IGNORE INTO webhook_events
         (id, object, page_id, event_type, payload, received_at, status)
       VALUES (?, ?, ?, ?, ?, ?, ?)`,
    )
    .bind(
      row.id,
      row.object,
      row.page_id,
      row.event_type,
      row.payload,
      row.received_at,
      row.status,
    )
    .run();
  return (result.meta?.changes ?? 0) > 0;
}

export async function markWebhookEvent(
  db: D1Database,
  id: string,
  status: 'processed' | 'ignored' | 'failed',
): Promise<void> {
  await db
    .prepare('UPDATE webhook_events SET status = ?, processed_at = ? WHERE id = ?')
    .bind(status, new Date().toISOString(), id)
    .run();
}

/**
 * Inserts a notification once; duplicate webhook deliveries are silently ignored.
 *
 * A live stream can arrive twice: once through `feed` (as a post with a post_id) and once through
 * `live_videos` (with both a video id and the same post id). The unique indexes on
 * facebook_post_id / facebook_live_video_id make the second insert a no-op, so the audience gets a
 * single alert for the stream. The same collision protects a post announced twice.
 */
export async function insertNotification(
  db: D1Database,
  event: FacebookEvent,
): Promise<boolean> {
  const now = new Date().toISOString();
  const result = await db
    .prepare(
      `INSERT OR IGNORE INTO notifications
         (id, event_id, facebook_post_id, facebook_live_video_id, notification_type, title,
          message, permalink, thumbnail_url, live_status, created_at, updated_at, published_at,
          delivery_status, delivery_attempts)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending', 0)`,
    )
    .bind(
      event.eventId,
      event.eventId,
      event.postId,
      event.liveVideoId,
      event.type,
      event.title,
      event.message,
      event.permalink,
      event.thumbnailUrl,
      event.liveStatus,
      now,
      now,
      event.publishedAt,
    )
    .run();
  return (result.meta?.changes ?? 0) > 0;
}

/**
 * Atomically claims one notification for delivery.
 * A stale `sending` row older than 5 minutes is reclaimable, so a crashed invocation cannot strand
 * a notification forever.
 */
export async function claimNotification(
  db: D1Database,
  id: string,
): Promise<boolean> {
  const now = new Date().toISOString();
  const staleBefore = new Date(Date.now() - STALE_SENDING_MILLIS).toISOString();
  const result = await db
    .prepare(
      `UPDATE notifications
          SET delivery_status = 'sending', delivery_attempts = delivery_attempts + 1, updated_at = ?
        WHERE id = ?
          AND (delivery_status IN ('pending', 'failed')
               OR (delivery_status = 'sending' AND updated_at < ?))`,
    )
    .bind(now, id, staleBefore)
    .run();
  return (result.meta?.changes ?? 0) > 0;
}

export async function markNotificationSent(db: D1Database, id: string): Promise<void> {
  const now = new Date().toISOString();
  await db
    .prepare(
      `UPDATE notifications
          SET delivery_status = 'sent', updated_at = ?, last_error = NULL, next_attempt_at = NULL
        WHERE id = ?`,
    )
    .bind(now, id)
    .run();
}

export async function markNotificationFailed(
  db: D1Database,
  id: string,
  error: string,
  retryable: boolean,
  attempt: number,
): Promise<void> {
  const now = new Date();
  const delaySeconds = Math.min(3600, 30 * 2 ** Math.max(0, attempt - 1));
  const nextAttempt = retryable
    ? new Date(now.getTime() + delaySeconds * 1000).toISOString()
    : null;
  await db
    .prepare(
      `UPDATE notifications
          SET delivery_status = ?, updated_at = ?, last_error = ?, next_attempt_at = ?
        WHERE id = ?`,
    )
    .bind(retryable ? 'failed' : 'skipped', now.toISOString(), error.slice(0, 300), nextAttempt, id)
    .run();
}

export async function markNotificationSkipped(
  db: D1Database,
  id: string,
  reason: string,
): Promise<void> {
  await db
    .prepare(
      `UPDATE notifications
          SET delivery_status = 'skipped', updated_at = ?, last_error = ?
        WHERE id = ?`,
    )
    .bind(new Date().toISOString(), reason.slice(0, 300), id)
    .run();
}

export async function recordDeliveryAttempt(
  db: D1Database,
  notificationId: string,
  status: 'sent' | 'retry' | 'skipped',
  httpStatus: number | null,
  error: string | null,
): Promise<void> {
  await db
    .prepare(
      `INSERT INTO delivery_attempts
         (notification_id, attempted_at, status, http_status, error)
       VALUES (?, ?, ?, ?, ?)`,
    )
    .bind(notificationId, new Date().toISOString(), status, httpStatus, error?.slice(0, 300) ?? null)
    .run();
}

/** Notifications whose retry window has arrived, oldest first. */
/**
 * Notifications that need a delivery attempt.
 *
 * Besides pending and retry rows, a `sending` row whose claim is older than the stale window is
 * returned: a Worker that died after claiming (or an FCM call that never returned) must not strand
 * a notification forever. The same window is used by [claimNotification], so a reclaimed row can
 * actually be claimed instead of being selected and rejected on every cron tick.
 */
export async function dueNotifications(db: D1Database, limit = 20): Promise<NotificationRow[]> {
  const now = new Date().toISOString();
  const staleBefore = new Date(Date.now() - STALE_SENDING_MILLIS).toISOString();
  const result = await db
    .prepare(
      `SELECT * FROM notifications
        WHERE (delivery_status IN ('pending', 'failed')
               AND (next_attempt_at IS NULL OR next_attempt_at <= ?))
           OR (delivery_status = 'sending' AND updated_at < ?)
        ORDER BY published_at ASC
        LIMIT ?`,
    )
    .bind(now, staleBefore, limit)
    .all<NotificationRow>();
  return result.results ?? [];
}

export const STALE_SENDING_MILLIS = 5 * 60 * 1000;

export async function listNotifications(
  db: D1Database,
  limit: number,
  before: string | null,
): Promise<NotificationRow[]> {
  if (before) {
    const result = await db
      .prepare(
        `SELECT * FROM notifications
          WHERE published_at < ?
          ORDER BY published_at DESC
          LIMIT ?`,
      )
      .bind(before, limit)
      .all<NotificationRow>();
    return result.results ?? [];
  }
  const result = await db
    .prepare(
      `SELECT * FROM notifications
        ORDER BY published_at DESC
        LIMIT ?`,
    )
    .bind(limit)
    .all<NotificationRow>();
  return result.results ?? [];
}

/** Marks a live notification as ended; no new "live started" notification is created. */
export async function markLiveEnded(
  db: D1Database,
  liveVideoId: string | null,
  postId: string | null,
): Promise<number> {
  const now = new Date().toISOString();
  let result: D1Result;
  if (liveVideoId) {
    result = await db
      .prepare(
        `UPDATE notifications
            SET live_status = 'ENDED', updated_at = ?
          WHERE facebook_live_video_id = ? OR id = ?`,
      )
      .bind(now, liveVideoId, `live:${liveVideoId}`)
      .run();
  } else if (postId) {
    result = await db
      .prepare(
        `UPDATE notifications
            SET live_status = 'ENDED', updated_at = ?
          WHERE facebook_post_id = ?`,
      )
      .bind(now, postId)
      .run();
  } else {
    return 0;
  }
  return result.meta?.changes ?? 0;
}

/** Webhook rows that still need their events stored (crash between insert and processing). */
export async function pendingWebhookEvents(
  db: D1Database,
  limit = 10,
  olderThanMillis = 60_000,
): Promise<WebhookEventRow[]> {
  const before = new Date(Date.now() - olderThanMillis).toISOString();
  const result = await db
    .prepare(
      `SELECT * FROM webhook_events
        WHERE status IN ('pending', 'failed') AND received_at <= ?
        ORDER BY received_at ASC
        LIMIT ?`,
    )
    .bind(before, limit)
    .all<WebhookEventRow>();
  return result.results ?? [];
}

/** Retention: 90 days by default and a hard cap on stored notifications. */
export async function prune(db: D1Database, retentionDays: number, maxRows: number): Promise<void> {
  const cutoff = new Date(Date.now() - retentionDays * 24 * 60 * 60 * 1000).toISOString();
  await db.prepare('DELETE FROM notifications WHERE published_at < ?').bind(cutoff).run();
  await db
    .prepare(
      `DELETE FROM notifications
        WHERE id NOT IN (
          SELECT id FROM notifications ORDER BY published_at DESC LIMIT ?
        )`,
    )
    .bind(maxRows)
    .run();
  await db
    .prepare('DELETE FROM webhook_events WHERE received_at < ?')
    .bind(new Date(Date.now() - 30 * 24 * 60 * 60 * 1000).toISOString())
    .run();
}
