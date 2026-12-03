import { describe, expect, it } from 'vitest';
import { classifyFcmStatus } from '../src/firebase';

describe('FCM failure classification', () => {
  it('retries transient failures with backoff', () => {
    expect(classifyFcmStatus(408).retryable).toBe(true);
    expect(classifyFcmStatus(429).retryable).toBe(true);
    expect(classifyFcmStatus(500).retryable).toBe(true);
    expect(classifyFcmStatus(503).retryable).toBe(true);
  });

  it('treats auth failures as one token-refresh retry', () => {
    const unauthorized = classifyFcmStatus(401);
    expect(unauthorized.auth).toBe(true);
    expect(unauthorized.retryable).toBe(true);
    expect(classifyFcmStatus(403).auth).toBe(true);
  });

  it('never retries a malformed message or an unknown topic', () => {
    for (const status of [400, 404, 422]) {
      const result = classifyFcmStatus(status);
      expect(result.retryable).toBe(false);
      expect(result.permanent).toBe(true);
    }
  });
});
