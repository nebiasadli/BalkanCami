import { describe, expect, it } from 'vitest';
import { parseWebhookPayload, verifyEventWithGraph } from '../src/facebook';

const PAGE = '100088432262080';
const now = new Date('2026-12-01T12:00:00.000Z');

function payload(changes: unknown[], pageId = PAGE) {
  return { object: 'page', entry: [{ id: pageId, time: now.getTime(), changes }] } as never;
}

describe('Facebook webhook filtering', () => {
  it('creates a notification for a new page post', () => {
    const parsed = parseWebhookPayload(
      payload([
        {
          field: 'feed',
          value: {
            item: 'status',
            verb: 'add',
            post_id: `${PAGE}_123`,
            message: '  Yeni   ders programı  ',
            created_time: '2026-12-01T11:00:00+0000',
          },
        },
      ]),
      PAGE,
      now,
    );
    expect(parsed.pageEvents).toHaveLength(1);
    const event = parsed.pageEvents[0]!;
    expect(event.eventId).toBe(`fb:${PAGE}:post:${PAGE}_123`);
    expect(event.message).toBe('Yeni ders programı');
    expect(event.permalink).toContain('facebook.com');
  });

  it('ignores comments, likes, reactions and edited posts', () => {
    const parsed = parseWebhookPayload(
      payload([
        { field: 'feed', value: { item: 'comment', post_id: `${PAGE}_1` } },
        { field: 'feed', value: { item: 'like', post_id: `${PAGE}_1` } },
        { field: 'feed', value: { item: 'reaction', post_id: `${PAGE}_1` } },
        { field: 'feed', value: { item: 'status', verb: 'edited', post_id: `${PAGE}_1` } },
        { field: 'feed', value: { item: 'status', verb: 'remove', post_id: `${PAGE}_1` } },
      ]),
      PAGE,
      now,
    );
    expect(parsed.pageEvents).toHaveLength(0);
    expect(parsed.ignored).toBe(5);
  });

  it('ignores events from another page', () => {
    const parsed = parseWebhookPayload(
      payload(
        [{ field: 'feed', value: { item: 'status', verb: 'add', post_id: 'other_1' } }],
        '999',
      ),
      PAGE,
      now,
    );
    expect(parsed.pageEvents).toHaveLength(0);
  });

  it('notifies a live stream that actually started and ignores scheduled ones', () => {
    const live = parseWebhookPayload(
      payload([
        {
          field: 'live_videos',
          value: { id: '555', status: 'live', title: 'Cuma sohbeti' },
        },
      ]),
      PAGE,
      now,
    );
    expect(live.pageEvents).toHaveLength(1);
    expect(live.pageEvents[0]!.type).toBe('live');
    expect(live.pageEvents[0]!.liveStatus).toBe('LIVE');

    const scheduled = parseWebhookPayload(
      payload([{ field: 'live_videos', value: { id: '556', status: 'scheduled' } }]),
      PAGE,
      now,
    );
    expect(scheduled.pageEvents).toHaveLength(0);
  });

  it('marks an ended live stream without creating a new notification', () => {
    const parsed = parseWebhookPayload(
      payload([{ field: 'live_videos', value: { id: '555', status: 'live_stopped' } }]),
      PAGE,
      now,
    );
    expect(parsed.pageEvents).toHaveLength(0);
    expect(parsed.liveEnded).toEqual([{ liveVideoId: '555', postId: null }]);
  });

  it('de-duplicates the same live stream arriving through feed and live_videos', () => {
    const parsed = parseWebhookPayload(
      payload([
        { field: 'live_videos', value: { id: '777', status: 'live' } },
        {
          field: 'feed',
          value: { item: 'video', verb: 'add', post_id: '777', message: 'Canlı' },
        },
      ]),
      PAGE,
      now,
    );
    const liveEvents = parsed.pageEvents.filter((event) => event.type === 'live');
    expect(liveEvents).toHaveLength(1);
  });
});

describe('Facebook freshness and Graph verification', () => {
  it('rejects a live event whose creation time is old', () => {
    const parsed = parseWebhookPayload(
      payload([
        {
          field: 'live_videos',
          value: {
            id: '999',
            status: 'live',
            creation_time: '2026-11-20T10:00:00+0000',
          },
        },
      ]),
      PAGE,
      now,
    );
    expect(parsed.pageEvents).toHaveLength(0);
  });

  it('rejects a post that is outside the freshness window', () => {
    const parsed = parseWebhookPayload(
      payload([
        {
          field: 'feed',
          value: {
            item: 'status',
            verb: 'add',
            post_id: `${PAGE}_old`,
            created_time: '2026-11-01T10:00:00+0000',
          },
        },
      ]),
      PAGE,
      now,
    );
    expect(parsed.pageEvents).toHaveLength(0);
  });

  it('uses the authoritative Graph permalink and rejects a foreign page', async () => {
    const config = {
      firebase: { projectId: '', clientEmail: '', privateKey: '', configured: false },
      meta: {
        appId: 'a',
        appSecret: 's',
        pageId: PAGE,
        pageAccessToken: 't',
        verifyToken: 'v',
        graphVersion: 'v27.0',
        configured: true,
      },
      notificationsEnabled: false,
      debugTopics: false,
      historyLimit: 50,
      retentionDays: 90,
      maxStoredNotifications: 500,
    };
    const event = {
      eventId: `fb:${PAGE}:post:P_1`,
      type: 'post' as const,
      postId: 'P_1',
      liveVideoId: null,
      title: 'Balkan Cami',
      message: 'x',
      permalink: 'https://www.facebook.com/guessed/P_1',
      thumbnailUrl: null,
      liveStatus: null,
      publishedAt: new Date().toISOString(),
    };
    const verified = await verifyEventWithGraph(
      config,
      event,
      (async () =>
        new Response(
          JSON.stringify({
            id: 'P_1',
            from: { id: PAGE },
            permalink_url: 'https://www.facebook.com/real/P_1',
            created_time: new Date().toISOString(),
            is_published: true,
          }),
          { status: 200, headers: { 'content-type': 'application/json' } },
        )) as unknown as typeof fetch,
    );
    expect(verified.verified).toBe(true);
    expect(verified.permalink).toBe('https://www.facebook.com/real/P_1');

    const foreign = await verifyEventWithGraph(
      config,
      event,
      (async () =>
        new Response(
          JSON.stringify({
            id: 'P_1',
            from: { id: '999' },
            permalink_url: 'https://www.facebook.com/real/P_1',
            created_time: new Date().toISOString(),
          }),
          { status: 200, headers: { 'content-type': 'application/json' } },
        )) as unknown as typeof fetch,
    );
    expect(foreign.verified).toBe(false);
    expect(foreign.reason).toBe('page_mismatch');
  });
});
