/**
 * Retry helpers for transient failures (FCM 429 / 5xx, network errors).
 * Permanent errors are never retried, so a bad configuration cannot loop forever.
 */

export interface RetryOptions {
  attempts: number;
  baseDelayMs: number;
  maxDelayMs: number;
  shouldRetry?: (error: unknown) => boolean;
}

export const DEFAULT_RETRY: RetryOptions = {
  attempts: 3,
  baseDelayMs: 200,
  maxDelayMs: 2_000,
};

/** Exponential backoff in milliseconds, capped at `maxDelayMs`. */
export function backoffDelay(attempt: number, options: RetryOptions = DEFAULT_RETRY): number {
  const exponent = Math.max(0, attempt - 1);
  return Math.min(options.maxDelayMs, options.baseDelayMs * 2 ** exponent);
}

export async function withRetry<T>(
  operation: (attempt: number) => Promise<T>,
  options: RetryOptions = DEFAULT_RETRY,
  sleep: (ms: number) => Promise<void> = defaultSleep,
): Promise<T> {
  let lastError: unknown;
  for (let attempt = 1; attempt <= options.attempts; attempt += 1) {
    try {
      return await operation(attempt);
    } catch (error) {
      lastError = error;
      const retry = options.shouldRetry ? options.shouldRetry(error) : true;
      if (!retry || attempt === options.attempts) throw error;
      await sleep(backoffDelay(attempt, options));
    }
  }
  throw lastError;
}

function defaultSleep(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms));
}
