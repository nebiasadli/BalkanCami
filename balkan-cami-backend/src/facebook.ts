/**
 * Facebook Page webhook parsing.
 *
 * Only public page content is accepted: new posts (text, photo, video, link) and a live stream
 * actually starting. Comments, likes, reactions, visitor posts, edits, deletions, scheduled
 * streams, ended streams and old content never create a notification.
 */

import type { AppConfig } from './config';

export type FacebookNotificationType = 'post' | 'live';

/** Events older than this are backlog, not news, and must not be pushed as a new post. */
export const MAX_CONTENT_AGE_MILLIS = 6 * 60 * 60 * 1000;
/** A small clock difference between Meta and the Worker is tolerated; a future date is not. */
export const MAX_FUTURE_SKEW_MILLIS = 10 * 60 * 1000;

export interface FacebookEvent {
  eventId: string;
  type: FacebookNotificationType;
  postId: string | null;
  liveVideoId: string | null;
  title: string;
  message: string;
  permalink: string | null;
  thumbnailUrl: string | null;
  liveStatus: 'LIVE' | null;
  publishedAt: string;
}

export interface LiveEndedEvent {
  liveVideoId: string | null;
  postId: string | null;
}

export interface ParsedWebhook {
  pageEvents: FacebookEvent[];
  liveEnded: LiveEndedEvent[];
  ignored: number;
}

interface FacebookChange {
  field?: string;
  value?: Record<string, unknown>;
}

interface FacebookEntry {
  id?: string;
  time?: number;
  changes?: FacebookChange[];
  messaging?: unknown;
}

interface FacebookPayload {
  object?: string;
  entry?: FacebookEntry[];
}

const POST_ITEMS = new Set(['post', 'photo', 'video', 'share', 'status']);
const ENDED_STATUSES = new Set(['live_stopped', 'vod', 'ended']);

/**
 * Structural validation before anything is written. The signature only proves Meta sent the body;
 * this keeps a malformed or absurdly large payload from reaching the database.
 */
export function isValidWebhookShape(payload: unknown): boolean {
  if (!payload || typeof payload !== 'object') return false;
  const candidate = payload as FacebookPayload;
  if (candidate.object !== 'page') return false;
  if (!Array.isArray(candidate.entry) || candidate.entry.length > 50) return false;
  return candidate.entry.every((entry) => {
    if (!entry || typeof entry !== 'object') return false;
    if (entry.changes === undefined) return true;
    return Array.isArray(entry.changes) && entry.changes.length <= 50;
  });
}

/** True when a Meta timestamp is recent enough to be announced. */
export function isRecentContent(iso: string, now: Date = new Date()): boolean {
  const parsed = new Date(iso);
  if (Number.isNaN(parsed.getTime())) return false;
  const age = now.getTime() - parsed.getTime();
  return age <= MAX_CONTENT_AGE_MILLIS && age >= -MAX_FUTURE_SKEW_MILLIS;
}

/** Extracts the public page events from a verified webhook payload. */
export function parseWebhookPayload(
  payload: FacebookPayload,
  expectedPageId: string,
  now: Date = new Date(),
): ParsedWebhook {
  const events: FacebookEvent[] = [];
  const liveEnded: LiveEndedEvent[] = [];
  let ignored = 0;

  if (payload.object !== 'page') {
    return { pageEvents: [], liveEnded: [], ignored: 1 };
  }

  for (const entry of payload.entry ?? []) {
    if (!entry.id || entry.id !== expectedPageId) {
      ignored += 1;
      continue;
    }
    for (const change of entry.changes ?? []) {
      const value = change.value ?? {};
      if (change.field === 'feed') {
        const parsed = parseFeedChange(value, expectedPageId, entry.time, now);
        if (parsed) events.push(parsed);
        else ignored += 1;
      } else if (change.field === 'live_videos') {
        const parsed = parseLiveChange(value, expectedPageId, entry.time, now);
        if (parsed.event) events.push(parsed.event);
        else if (parsed.ended) liveEnded.push(parsed.ended);
        else ignored += 1;
      } else {
        ignored += 1;
      }
    }
  }

  // A stream can arrive through feed and live_videos at once; keep a single live notification.
  const deduped = new Map<string, FacebookEvent>();
  for (const event of events) {
    const existing = deduped.get(event.eventId);
    if (!existing) {
      deduped.set(event.eventId, event);
      continue;
    }
    deduped.set(event.eventId, {
      ...existing,
      permalink: existing.permalink ?? event.permalink,
      thumbnailUrl: existing.thumbnailUrl ?? event.thumbnailUrl,
      message: existing.message || event.message,
    });
  }

  return { pageEvents: [...deduped.values()], liveEnded, ignored };
}

function parseFeedChange(
  value: Record<string, unknown>,
  pageId: string,
  entryTime: number | undefined,
  now: Date,
): FacebookEvent | null {
  const item = String(value.item ?? '').toLowerCase();
  if (!POST_ITEMS.has(item)) return null;

  // Only new content from the page itself.
  if (value.verb && String(value.verb).toLowerCase() !== 'add') return null;
  if (value.from && String((value.from as Record<string, unknown>).id ?? '') !== pageId) {
    return null;
  }
  if (value.is_hidden === true || value.is_deleted === true) return null;

  const postId = stringOf(value.post_id);
  if (!postId) return null;

  const message = truncate(stringOf(value.message) ?? '', 180);
  const createdTime = stringOf(value.created_time);
  const publishedAt = isoDate(createdTime, entryTime, now);
  // A webhook delivered late during a backlog must not announce an old post today. The Graph
  // verification repeats this check against Facebook's own timestamp.
  if (!isRecentContent(publishedAt, now)) return null;
  return {
    eventId: `fb:${pageId}:post:${postId}`,
    type: 'post',
    postId,
    liveVideoId: null,
    title: 'Balkan Cami',
    message,
    // Provisional only; a verified Graph permalink replaces it before storage when available.
    permalink: buildPostPermalink(pageId, postId),
    thumbnailUrl: httpsUrl(stringOf(value.picture)),
    liveStatus: null,
    publishedAt,
  };
}

function parseLiveChange(
  value: Record<string, unknown>,
  pageId: string,
  entryTime: number | undefined,
  now: Date,
): { event: FacebookEvent | null; ended: LiveEndedEvent | null } {
  const status = String(value.status ?? '').toLowerCase();
  const liveVideoId = stringOf(value.id) ?? stringOf(value.video_id);
  const postId = stringOf(value.post_id);

  if (ENDED_STATUSES.has(status)) {
    return { event: null, ended: { liveVideoId, postId } };
  }
  if (status !== 'live' || !liveVideoId) {
    // Scheduled / unpublished streams are not announcements.
    return { event: null, ended: null };
  }

  const publishedAt = isoDate(stringOf(value.creation_time), entryTime, now);
  if (!isRecentContent(publishedAt, now)) {
    // An old or replayed live event must never be announced as a new stream.
    return { event: null, ended: null };
  }

  return {
    event: {
      eventId: `fb:${pageId}:live:${liveVideoId}`,
      type: 'live',
      postId,
      liveVideoId,
      title: 'Balkan Cami',
      message: truncate(stringOf(value.description) ?? stringOf(value.title) ?? '', 180),
      permalink: buildLivePermalink(pageId, liveVideoId),
      thumbnailUrl: httpsUrl(stringOf(value.picture)),
      liveStatus: 'LIVE',
      publishedAt,
    },
    ended: null,
  };
}

export interface GraphVerification {
  verified: boolean;
  reason: string;
  permalink: string | null;
  publishedAt: string | null;
}

export const GRAPH_BASE_URL = 'https://graph.facebook.com';

/**
 * Confirms with the Graph API that the object really belongs to the page, is public and is new.
 *
 * An event is never trusted just because the webhook said so: the webhook body is attacker-shaped
 * input after a token leak, while the Graph response is Facebook's own record. The verified
 * `permalink_url` is used instead of guessing a URL from ids.
 */
export async function verifyEventWithGraph(
  config: AppConfig,
  event: FacebookEvent,
  fetchImpl: typeof fetch = fetch,
): Promise<GraphVerification> {
  if (!config.meta.pageId || !config.meta.pageAccessToken) {
    return { verified: false, reason: 'meta_not_configured', permalink: null, publishedAt: null };
  }
  const objectId = event.type === 'live' ? event.liveVideoId : event.postId;
  if (!objectId) {
    return { verified: false, reason: 'missing_object_id', permalink: null, publishedAt: null };
  }
  const fields = event.type === 'live'
    ? 'id,from{id},permalink_url,creation_time,status'
    : 'id,from{id},permalink_url,created_time,is_published';
  const url = `${GRAPH_BASE_URL}/${config.meta.graphVersion}/${encodeURIComponent(objectId)}` +
    `?fields=${encodeURIComponent(fields)}` +
    `&access_token=${encodeURIComponent(config.meta.pageAccessToken)}`;

  let payload: Record<string, unknown>;
  try {
    const response = await fetchImpl(url, { method: 'GET' });
    if (!response.ok) {
      return { verified: false, reason: `graph_http_${response.status}`, permalink: null, publishedAt: null };
    }
    payload = (await response.json()) as Record<string, unknown>;
  } catch {
    return { verified: false, reason: 'graph_unreachable', permalink: null, publishedAt: null };
  }
  if (payload.error) {
    return { verified: false, reason: 'graph_error', permalink: null, publishedAt: null };
  }
  if (String(payload.id ?? '') !== objectId) {
    return { verified: false, reason: 'object_id_mismatch', permalink: null, publishedAt: null };
  }
  const from = payload.from as Record<string, unknown> | undefined;
  if (String(from?.id ?? '') !== config.meta.pageId) {
    return { verified: false, reason: 'page_mismatch', permalink: null, publishedAt: null };
  }
  if (payload.is_published === false) {
    return { verified: false, reason: 'not_public', permalink: null, publishedAt: null };
  }
  if (event.type === 'live' && String(payload.status ?? '').toUpperCase() !== 'LIVE') {
    return { verified: false, reason: 'not_live', permalink: null, publishedAt: null };
  }
  const created = stringOf(payload.creation_time) ?? stringOf(payload.created_time);
  const publishedAt = created ? isoDate(created, undefined, new Date()) : event.publishedAt;
  if (!isRecentContent(publishedAt)) {
    return { verified: false, reason: 'stale_content', permalink: null, publishedAt };
  }
  const permalink = httpsUrl(stringOf(payload.permalink_url));
  return {
    verified: true,
    reason: 'ok',
    permalink: permalink ?? event.permalink,
    publishedAt,
  };
}

/** Canonical permalink derived from a Facebook-verified post id. */
export function buildPostPermalink(pageId: string, postId: string): string {
  return `https://www.facebook.com/${encodeURIComponent(pageId)}/posts/${encodeURIComponent(postId)}`;
}

/** Canonical permalink derived from a Facebook-verified live video id. */
export function buildLivePermalink(pageId: string, liveVideoId: string): string {
  return `https://www.facebook.com/${encodeURIComponent(pageId)}/videos/${encodeURIComponent(liveVideoId)}`;
}

function stringOf(value: unknown): string | null {
  if (typeof value === 'string' && value.trim().length > 0) return value.trim();
  if (typeof value === 'number' && Number.isFinite(value)) return String(value);
  return null;
}

function httpsUrl(value: string | null): string | null {
  if (!value) return null;
  return value.startsWith('https://') ? value : null;
}

function truncate(value: string, max: number): string {
  const clean = value.replace(/\s+/g, ' ').trim();
  return clean.length <= max ? clean : `${clean.slice(0, max - 1)}…`;
}

function isoDate(created: string | null, entryTime: number | undefined, now: Date): string {
  if (created) {
    const parsed = new Date(created);
    if (!Number.isNaN(parsed.getTime())) return parsed.toISOString();
  }
  if (entryTime && Number.isFinite(entryTime)) {
    // Meta sometimes sends seconds instead of milliseconds.
    const millis = entryTime < 10_000_000_000 ? entryTime * 1000 : entryTime;
    return new Date(millis).toISOString();
  }
  return now.toISOString();
}
