import { beforeEach, describe, expect, it } from 'vitest';
import type { AppConfig, Env } from '../src/config';
import { handleEvent, reprocessPendingEvents } from '../src/webhook';
import { computeMetaSignature } from '../src/security';
import { insertWebhookEvent } from '../src/database';
import { createTestDatabase, row, rows, type TestDatabase } from './helpers/d1';

const PAGE = '100088432262080';
const SECRET = 'test-app-secret';

function testConfig(): AppConfig {
  return {
    firebase: { projectId: '', clientEmail: '', privateKey: '', configured: false },
    meta: {
      appId: 'app',
      appSecret: SECRET,
      pageId: PAGE,
      pageAccessToken: 'page-token',
      verifyToken: 'verify',
      graphVersion: 'v27.0',
      configured: true,
    },
    notificationsEnabled: false,
    debugTopics: false,
    historyLimit: 50,
    retentionDays: 90,
    maxStoredNotifications: 500,
  };
}

/** A Graph API stand-in that reports the object as owned by the page, public and fresh. */
function graphFetch(options: { pageId?: string; status?: string; old?: boolean } = {}): typeof fetch {
  return (async (input: RequestInfo | URL) => {
    const url = String(input);
    const id = decodeURIComponent(url.split('?')[0]!.split('/').pop()!);
    const isLive = url.includes('creation_time');
    const created = new Date(Date.now() - (options.old ? 12 * 3600_000 : 60_000)).toISOString();
    return new Response(
      JSON.stringify({
        id,
        from: { id: options.pageId ?? PAGE },
        permalink_url: `https://www.facebook.com/verified/${id}`,
        is_published: true,
        ...(isLive
          ? { status: options.status ?? 'LIVE', creation_time: created }
          : { created_time: created }),
      }),
      { status: 200, headers: { 'content-type': 'application/json' } },
    );
  }) as typeof fetch;
}

function feedBody(postId = 'P_100'): string {
  return JSON.stringify({
    object: 'page',
    entry: [
      {
        id: PAGE,
        time: Date.now(),
        changes: [
          {
            field: 'feed',
            value: {
              item: 'status',
              verb: 'add',
              post_id: postId,
              message: 'Yeni duyuru',
              created_time: new Date().toISOString(),
            },
          },
        ],
      },
    ],
  });
}

function liveBody(liveId = 'V_100', status = 'live', postId = 'P_100'): string {
  return JSON.stringify({
    object: 'page',
    entry: [
      {
        id: PAGE,
        time: Date.now(),
        changes: [
          {
            field: 'live_videos',
            value: {
              id: liveId,
              post_id: postId,
              status,
              title: 'Cuma sohbeti',
              creation_time: new Date().toISOString(),
            },
          },
        ],
      },
    ],
  });
}

async function post(
  db: TestDatabase,
  body: string,
  options: { signature?: string; fetchImpl?: typeof fetch } = {},
): Promise<Response> {
  const signature = options.signature ?? (await computeMetaSignature(body, SECRET));
  const signatureHeader = signature.startsWith('sha256=') ? signature : `sha256=${signature}`;
  return handleEvent(
    new Request('https://worker.test/webhook', {
      method: 'POST',
      body,
      headers: { 'x-hub-signature-256': signatureHeader },
    }),
    {
      env: { DB: db.d1 } as unknown as Env,
      config: testConfig(),
      waitUntil: () => undefined,
      fetchImpl: options.fetchImpl ?? graphFetch(),
    },
  );
}

describe('Meta webhook pipeline', () => {
  let db: TestDatabase;

  beforeEach(() => {
    db = createTestDatabase();
  });

  it('stores a verified post with the Graph permalink', async () => {
    const response = await post(db, feedBody());
    expect(response.status).toBe(200);
    const stored = row<{ permalink: string }>(
      db,
      'SELECT permalink FROM notifications WHERE id = ?',
      `fb:${PAGE}:post:P_100`,
    );
    expect(stored?.permalink).toBe('https://www.facebook.com/verified/P_100');
  });

  it('rejects a body with an invalid signature before parsing it', async () => {
    const response = await post(db, feedBody(), { signature: 'sha256=' + '0'.repeat(64) });
    expect(response.status).toBe(401);
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(0);
  });

  it('acknowledges a duplicate delivery without creating a second row', async () => {
    const body = feedBody();
    expect((await post(db, body)).status).toBe(200);
    const duplicate = await post(db, body);
    expect(await duplicate.json()).toMatchObject({ duplicate: true });
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(1);
  });

  it('ignores a post that Graph reports as belonging to another page', async () => {
    const response = await post(db, feedBody(), { fetchImpl: graphFetch({ pageId: '999' }) });
    expect(response.status).toBe(200);
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(0);
  });

  it('ignores a stale post that Graph says is not new', async () => {
    await post(db, feedBody(), { fetchImpl: graphFetch({ old: true }) });
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(0);
  });

  it('does not re-announce an ended live stream as a new broadcast', async () => {
    await post(db, liveBody('V_100', 'live'));
    await post(db, liveBody('V_100', 'live_stopped'));
    const live = row<{ live_status: string }>(
      db,
      'SELECT live_status FROM notifications WHERE facebook_live_video_id = ?',
      'V_100',
    );
    expect(live?.live_status).toBe('ENDED');
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(1);
  });

  it('marks the webhook row failed when storing fails, then replays it idempotently', async () => {
    // Simulate a crash mid-write by removing the notifications table for the first attempt.
    db.raw.exec('ALTER TABLE notifications RENAME TO notifications_broken');
    const response = await post(db, feedBody());
    expect(response.status).toBe(500);
    const failed = rows<{ status: string }>(db, 'SELECT status FROM webhook_events');
    expect(failed[0]?.status).toBe('failed');

    db.raw.exec('ALTER TABLE notifications_broken RENAME TO notifications');
    // The replay worker only picks rows older than a minute, so the crashed row must age first.
    db.raw
      .prepare('UPDATE webhook_events SET received_at = ?')
      .run(new Date(Date.now() - 120_000).toISOString());
    const replayed = await reprocessPendingEvents(
      { DB: db.d1 } as unknown as Env,
      testConfig(),
      graphFetch(),
    );
    expect(replayed).toBe(1);
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(1);

    // A second replay must not duplicate anything.
    await reprocessPendingEvents({ DB: db.d1 } as unknown as Env, testConfig(), graphFetch());
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(1);
  });

  it('replays a pending row written before the notification insert', async () => {
    const event = {
      eventId: `fb:${PAGE}:post:P_777`,
      type: 'post' as const,
      postId: 'P_777',
      liveVideoId: null,
      title: 'Balkan Cami',
      message: 'Yeni duyuru',
      permalink: 'https://www.facebook.com/verified/P_777',
      thumbnailUrl: null,
      liveStatus: null,
      publishedAt: new Date().toISOString(),
    };
    await insertWebhookEvent(db.d1, {
      id: 'wh-pending',
      object: 'page',
      page_id: PAGE,
      event_type: 'page',
      payload: JSON.stringify({ pageEvents: [event], liveEnded: [] }),
      received_at: new Date(Date.now() - 120_000).toISOString(),
      status: 'pending',
    });
    const processed = await reprocessPendingEvents(
      { DB: db.d1 } as unknown as Env,
      testConfig(),
      graphFetch(),
    );
    expect(processed).toBe(1);
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(1);
  });
});
