import { beforeEach, describe, expect, it } from 'vitest';
import type { FacebookEvent } from '../src/facebook';
import {
  claimNotification,
  dueNotifications,
  insertNotification,
  markLiveEnded,
  prune,
  insertWebhookEvent,
} from '../src/database';
import { createTestDatabase, row, rows, type TestDatabase } from './helpers/d1';

const PAGE = '100088432262080';

function postEvent(overrides: Partial<FacebookEvent> = {}): FacebookEvent {
  return {
    eventId: `fb:${PAGE}:post:P_1`,
    type: 'post',
    postId: 'P_1',
    liveVideoId: null,
    title: 'Balkan Cami',
    message: 'Yeni duyuru',
    permalink: 'https://www.facebook.com/verified/P_1',
    thumbnailUrl: null,
    liveStatus: null,
    publishedAt: new Date().toISOString(),
    ...overrides,
  };
}

describe('D1 notification queue', () => {
  let db: TestDatabase;

  beforeEach(() => {
    db = createTestDatabase();
  });

  it('stores a notification once and ignores a duplicate event id', async () => {
    expect(await insertNotification(db.d1, postEvent())).toBe(true);
    expect(await insertNotification(db.d1, postEvent())).toBe(false);
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(1);
  });

  it('does not announce the same live stream twice through feed and live_videos', async () => {
    const feedPost = postEvent({ eventId: 'fb:page:post:LIVE_9', postId: 'LIVE_9' });
    const liveEvent = postEvent({
      eventId: 'fb:page:live:LIVE_9',
      type: 'live',
      postId: 'LIVE_9',
      liveVideoId: 'LIVE_9',
      liveStatus: 'LIVE',
    });
    expect(await insertNotification(db.d1, feedPost)).toBe(true);
    expect(await insertNotification(db.d1, liveEvent)).toBe(false);
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(1);
  });

  it('reclaims a notification stuck in sending after the stale window', async () => {
    await insertNotification(db.d1, postEvent());
    const stale = new Date(Date.now() - 6 * 60 * 1000).toISOString();
    db.raw
      .prepare("UPDATE notifications SET delivery_status = 'sending', updated_at = ? WHERE id = ?")
      .run(stale, `fb:${PAGE}:post:P_1`);

    const due = await dueNotifications(db.d1, 10);
    expect(due.map((item) => item.id)).toContain(`fb:${PAGE}:post:P_1`);
    expect(await claimNotification(db.d1, `fb:${PAGE}:post:P_1`)).toBe(true);
    const claimed = row<{ delivery_attempts: number; delivery_status: string }>(
      db,
      'SELECT delivery_attempts, delivery_status FROM notifications WHERE id = ?',
      `fb:${PAGE}:post:P_1`,
    );
    expect(claimed?.delivery_status).toBe('sending');
    expect(claimed?.delivery_attempts).toBe(1);
  });

  it('does not reclaim a fresh sending row claimed by another invocation', async () => {
    await insertNotification(db.d1, postEvent());
    db.raw
      .prepare("UPDATE notifications SET delivery_status = 'sending', updated_at = ? WHERE id = ?")
      .run(new Date().toISOString(), `fb:${PAGE}:post:P_1`);
    expect(await dueNotifications(db.d1, 10)).toHaveLength(0);
    expect(await claimNotification(db.d1, `fb:${PAGE}:post:P_1`)).toBe(false);
  });

  it('marks a live stream as ended without creating a new notification', async () => {
    await insertNotification(
      db.d1,
      postEvent({
        eventId: 'fb:page:live:V_5',
        type: 'live',
        postId: 'P_5',
        liveVideoId: 'V_5',
        liveStatus: 'LIVE',
      }),
    );
    const changed = await markLiveEnded(db.d1, 'V_5', null);
    expect(changed).toBe(1);
    expect(
      row<{ live_status: string }>(
        db,
        'SELECT live_status FROM notifications WHERE facebook_live_video_id = ?',
        'V_5',
      )?.live_status,
    ).toBe('ENDED');
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(1);
  });

  it('prunes old notifications and webhook rows', async () => {
    await insertNotification(
      db.d1,
      postEvent({ eventId: 'old', publishedAt: new Date(Date.now() - 120 * 86400000).toISOString() }),
    );
    await insertWebhookEvent(db.d1, {
      id: 'wh-old',
      object: 'page',
      page_id: PAGE,
      event_type: 'page',
      payload: '{}',
      received_at: new Date(Date.now() - 60 * 86400000).toISOString(),
      status: 'processed',
    });
    await prune(db.d1, 90, 500);
    expect(rows(db, 'SELECT id FROM notifications')).toHaveLength(0);
    expect(rows(db, 'SELECT id FROM webhook_events')).toHaveLength(0);
  });
});
