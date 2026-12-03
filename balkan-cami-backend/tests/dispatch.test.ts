import { describe, expect, it, vi } from 'vitest';
import { topicFor, PRODUCTION_TOPICS, DEBUG_TOPICS } from '../src/notifications';
import { backoffDelay, withRetry } from '../src/retry';

describe('topic routing', () => {
  it('keeps production and debug topics apart', () => {
    expect(topicFor('post')).toBe(PRODUCTION_TOPICS.post);
    expect(topicFor('live')).toBe(PRODUCTION_TOPICS.live);
    expect(topicFor('post', true)).toBe(DEBUG_TOPICS.post);
    expect(topicFor('live', true)).toBe(DEBUG_TOPICS.live);
    expect(topicFor('post')).not.toBe(topicFor('post', true));
  });
});

describe('retry helper', () => {
  it('backs off exponentially up to the cap', () => {
    expect(backoffDelay(1)).toBe(200);
    expect(backoffDelay(2)).toBe(400);
    expect(backoffDelay(10)).toBe(2000);
  });

  it('stops after the configured attempts', async () => {
    const operation = vi.fn().mockRejectedValue(new Error('boom'));
    await expect(
      withRetry(operation, { attempts: 3, baseDelayMs: 1, maxDelayMs: 1 }, async () => {}),
    ).rejects.toThrow('boom');
    expect(operation).toHaveBeenCalledTimes(3);
  });
});
