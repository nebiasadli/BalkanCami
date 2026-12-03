/**
 * Balkan Cami notifications Worker.
 *
 * Routes:
 *   GET  /health         → liveness / configuration summary (no secrets)
 *   GET  /webhook        → Meta verification handshake
 *   POST /webhook        → signed Meta page events
 *   GET  /notifications  → public Facebook notification history (paginated)
 *   GET  /notifications/:id
 */

import { describeConfig, readConfig, type Env } from './config';
import { listNotifications, prune, type NotificationRow } from './database';
import { handleEvent, handleScheduled, handleVerification } from './webhook';
import { sanitizeError, sha256Hex } from './security';

interface ExecutionContextLike {
  waitUntil(promise: Promise<unknown>): void;
}

export default {
  async fetch(request: Request, env: Env, ctx: ExecutionContextLike): Promise<Response> {
    const url = new URL(request.url);
    const config = readConfig(env);

    try {
      if (url.pathname === '/health' && request.method === 'GET') {
        return await health(env, config);
      }
      if (url.pathname === '/webhook' && request.method === 'GET') {
        return handleVerification(request, config);
      }
      if (url.pathname === '/webhook' && request.method === 'POST') {
        return await handleEvent(request, { env, config, waitUntil: ctx.waitUntil.bind(ctx) });
      }
      if (url.pathname === '/notifications' && request.method === 'GET') {
        return await history(request, env, config);
      }
      if (url.pathname.startsWith('/notifications/') && request.method === 'GET') {
        return await historyItem(url.pathname.split('/').pop() ?? '', env);
      }
      return json({ error: 'not_found' }, 404);
    } catch (error) {
      // Log a sanitized message only; never a token or a private key.
      console.error('request failed:', sanitizeError(error));
      return json({ error: 'internal_error' }, 500);
    }
  },

  async scheduled(_event: ScheduledEvent, env: Env, ctx: ExecutionContextLike): Promise<void> {
    const config = readConfig(env);
    ctx.waitUntil(handleScheduled(env, config));
  },
};

async function health(env: Env, config: ReturnType<typeof readConfig>): Promise<Response> {
  let database = 'unavailable';
  try {
    await env.DB.prepare('SELECT 1 AS ok').first();
    database = 'ok';
  } catch {
    database = 'error';
  }
  return json({
    status: database === 'ok' ? 'ok' : 'degraded',
    time: new Date().toISOString(),
    database,
    ...describeConfig(config),
  });
}

async function history(
  request: Request,
  env: Env,
  config: ReturnType<typeof readConfig>,
): Promise<Response> {
  const url = new URL(request.url);
  const requested = Number.parseInt(url.searchParams.get('limit') ?? '', 10);
  const limit = Number.isFinite(requested)
    ? Math.min(config.historyLimit, Math.max(1, requested))
    : config.historyLimit;
  const before = url.searchParams.get('before');

  const rows = await listNotifications(env.DB, limit, before);
  const next = rows.length === limit ? rows[rows.length - 1]?.published_at ?? null : null;

  // Pruning is cheap and idempotent; run it in the background so the read stays fast.
  return json(
    {
      items: rows.map(toPublicItem),
      next,
      limit,
    },
    200,
    {
      // Short cache: public content, but new posts should appear quickly.
      'cache-control': 'public, max-age=60',
    },
  );
}

async function historyItem(id: string, env: Env): Promise<Response> {
  if (!id) return json({ error: 'not_found' }, 404);
  const row = await env.DB.prepare('SELECT * FROM notifications WHERE id = ?')
    .bind(id)
    .first<NotificationRow>();
  if (!row) return json({ error: 'not_found' }, 404);
  return json(toPublicItem(row), 200, { 'cache-control': 'public, max-age=60' });
}

function toPublicItem(row: NotificationRow) {
  return {
    id: row.id,
    event_id: row.id,
    type: row.notification_type,
    title: row.title,
    message: row.message,
    permalink: row.permalink,
    thumbnail_url: row.thumbnail_url,
    live_status: row.live_status,
    published_at: row.published_at,
  };
}

function json(
  body: unknown,
  status = 200,
  headers: Record<string, string> = {},
): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      'content-type': 'application/json; charset=utf-8',
      'cache-control': 'no-store',
      ...headers,
    },
  });
}

/** Exposed for the scheduled handler and tests. */
export { prune, sha256Hex };
