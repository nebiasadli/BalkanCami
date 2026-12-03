/**
 * Meta webhook endpoints.
 *
 * GET  /webhook: hub.mode / hub.verify_token / hub.challenge handshake.
 * POST /webhook: X-Hub-Signature-256 verified against the raw request bytes, then the parsed events
 * are stored durably and dispatched in the background.
 *
 * Reliability model:
 *   1. the raw body is authenticated and shape-checked before any work;
 *   2. a webhook row is written with the *parsed* page events only (no raw body, no comments or
 *      profile data), so a crash can be replayed idempotently by the scheduled handler;
 *   3. each event is verified with the Graph API (same page, public, recent) and its verified
 *      permalink replaces any guessed URL;
 *   4. notification inserts are idempotent, so replaying the row cannot duplicate a push.
 */

import type { AppConfig, Env } from './config';
import {
  insertNotification,
  insertWebhookEvent,
  markLiveEnded,
  markWebhookEvent,
  pendingWebhookEvents,
} from './database';
import {
  isValidWebhookShape,
  parseWebhookPayload,
  verifyEventWithGraph,
  type FacebookEvent,
  type LiveEndedEvent,
} from './facebook';
import { dispatchDue } from './notifications';
import { prune } from './database';
import { sanitizeError, sha256Hex, verifyMetaSignature } from './security';

export interface WebhookContext {
  env: Env;
  config: AppConfig;
  waitUntil: (promise: Promise<unknown>) => void;
  fetchImpl?: typeof fetch;
}

/** Meta payloads are tiny; anything larger is rejected before JSON parsing. */
export const MAX_WEBHOOK_BYTES = 512 * 1024;

export function handleVerification(request: Request, config: AppConfig): Response {
  const url = new URL(request.url);
  const mode = url.searchParams.get('hub.mode');
  const token = url.searchParams.get('hub.verify_token') ?? '';
  const challenge = url.searchParams.get('hub.challenge') ?? '';

  if (mode !== 'subscribe') return new Response('Forbidden', { status: 403 });
  if (!config.meta.verifyToken || token !== config.meta.verifyToken) {
    return new Response('Forbidden', { status: 403 });
  }
  return new Response(challenge, {
    status: 200,
    headers: { 'content-type': 'text/plain; charset=utf-8' },
  });
}

export async function handleEvent(
  request: Request,
  context: WebhookContext,
): Promise<Response> {
  const { env, config } = context;
  const rawBytes = new Uint8Array(await request.arrayBuffer());

  if (rawBytes.byteLength > MAX_WEBHOOK_BYTES) {
    return json({ error: 'payload_too_large' }, 413);
  }
  const signature = request.headers.get('x-hub-signature-256');
  if (!config.meta.appSecret) {
    // Without an App Secret no signature can be verified, so nothing is accepted.
    return json({ error: 'meta_not_configured' }, 503);
  }
  const valid = await verifyMetaSignature(rawBytes, signature, config.meta.appSecret);
  if (!valid) {
    return json({ error: 'invalid_signature' }, 401);
  }

  const rawBody = new TextDecoder().decode(rawBytes);
  let payload: unknown;
  try {
    payload = JSON.parse(rawBody);
  } catch {
    return json({ error: 'invalid_json' }, 400);
  }
  if (!isValidWebhookShape(payload)) {
    return json({ error: 'invalid_payload' }, 400);
  }

  const parsed = parseWebhookPayload(
    payload as Parameters<typeof parseWebhookPayload>[0],
    config.meta.pageId,
  );
  const eventRowId = await sha256Hex(rawBody);

  // Only the parsed page events are kept: no raw body, no comments, no user profile data.
  const stored = JSON.stringify({
    pageEvents: parsed.pageEvents,
    liveEnded: parsed.liveEnded,
  });
  const inserted = await insertWebhookEvent(env.DB, {
    id: eventRowId,
    object: 'page',
    page_id: config.meta.pageId || null,
    event_type: 'page',
    payload: stored,
    received_at: new Date().toISOString(),
    status: parsed.pageEvents.length > 0 || parsed.liveEnded.length > 0 ? 'pending' : 'ignored',
  });

  if (!inserted) {
    // Duplicate webhook delivery: acknowledge without creating anything new.
    return json({ received: true, duplicate: true }, 200);
  }

  try {
    const result = await storeParsedEvents(env, config, parsed, context.fetchImpl);
    await markWebhookEvent(env.DB, eventRowId, 'processed');
    context.waitUntil(
      dispatchDue(env, config).catch(() => {
        // The rows stay pending; the scheduled run retries them.
      }),
    );
    return json({ received: true, stored: result.stored, ignored: result.ignored }, 200);
  } catch (error) {
    // A partial failure leaves the row 'failed' and returns 500 so Meta retries; the scheduled
    // handler also picks the row up, and the idempotent inserts make the retry safe.
    await markWebhookEvent(env.DB, eventRowId, 'failed').catch(() => undefined);
    console.error('webhook processing failed:', sanitizeError(error));
    return json({ error: 'processing_failed' }, 500);
  }
}

interface StoreResult {
  stored: number;
  ignored: number;
}

/**
 * Verifies and stores parsed events. Safe to call twice for the same payload: unique indexes and
 * INSERT OR IGNORE make the second pass a no-op.
 */
async function storeParsedEvents(
  env: Env,
  config: AppConfig,
  parsed: { pageEvents: FacebookEvent[]; liveEnded: LiveEndedEvent[] },
  fetchImpl: typeof fetch = fetch,
): Promise<StoreResult> {
  let stored = 0;
  let ignored = 0;

  for (const event of parsed.pageEvents) {
    const verification = await verifyEventWithGraph(config, event, fetchImpl);
    if (!verification.verified) {
      ignored += 1;
      continue;
    }
    const verifiedEvent: FacebookEvent = {
      ...event,
      permalink: verification.permalink ?? event.permalink,
      publishedAt: verification.publishedAt ?? event.publishedAt,
    };
    if (await insertNotification(env.DB, verifiedEvent)) stored += 1;
  }
  for (const ended of parsed.liveEnded) {
    await markLiveEnded(env.DB, ended.liveVideoId, ended.postId);
  }
  return { stored, ignored };
}

/**
 * Replays webhook rows that were interrupted before their notifications were written. Called from
 * the cron handler; the 60 second age guard avoids racing a request that is still in flight.
 */
export async function reprocessPendingEvents(
  env: Env,
  config: AppConfig,
  fetchImpl: typeof fetch = fetch,
): Promise<number> {
  const rows = await pendingWebhookEvents(env.DB, 5);
  let processed = 0;
  for (const row of rows) {
    try {
      const parsed = JSON.parse(row.payload) as {
        pageEvents?: FacebookEvent[];
        liveEnded?: LiveEndedEvent[];
      };
      await storeParsedEvents(
        env,
        config,
        {
          pageEvents: Array.isArray(parsed.pageEvents) ? parsed.pageEvents : [],
          liveEnded: Array.isArray(parsed.liveEnded) ? parsed.liveEnded : [],
        },
        fetchImpl,
      );
      await markWebhookEvent(env.DB, row.id, 'processed');
      processed += 1;
    } catch (error) {
      // Stay failed; the next cron run tries again without blocking the others.
      console.error('webhook replay failed:', sanitizeError(error));
    }
  }
  return processed;
}

/** Scheduled entry point: replays interrupted webhooks, retries FCM and prunes storage. */
export async function handleScheduled(env: Env, config: AppConfig): Promise<void> {
  try {
    await reprocessPendingEvents(env, config);
  } catch (error) {
    console.error('scheduled replay failed:', sanitizeError(error));
  }
  try {
    await dispatchDue(env, config);
  } catch (error) {
    console.error('scheduled dispatch failed:', sanitizeError(error));
  }
  try {
    await prune(env.DB, config.retentionDays, config.maxStoredNotifications);
  } catch (error) {
    console.error('scheduled prune failed:', sanitizeError(error));
  }
}

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      'content-type': 'application/json; charset=utf-8',
      'cache-control': 'no-store',
    },
  });
}
