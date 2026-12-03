import { describe, expect, it } from 'vitest';
import { computeMetaSignature, sanitizeError, verifyMetaSignature } from '../src/security';
import { normalizePrivateKey, readConfig, type Env } from '../src/config';

describe('Meta webhook signature', () => {
  const secret = 'test-app-secret';
  const body = JSON.stringify({ object: 'page', entry: [] });

  it('accepts a valid sha256 signature', async () => {
    const header = await computeMetaSignature(body, secret);
    expect(await verifyMetaSignature(body, header, secret)).toBe(true);
  });

  it('rejects a tampered body', async () => {
    const header = await computeMetaSignature(body, secret);
    expect(await verifyMetaSignature(`${body} `, header, secret)).toBe(false);
  });

  it('rejects a missing header, a wrong format or an empty secret', async () => {
    expect(await verifyMetaSignature(body, null, secret)).toBe(false);
    expect(await verifyMetaSignature(body, 'sha1=abc', secret)).toBe(false);
    expect(await verifyMetaSignature(body, 'sha256=zz', secret)).toBe(false);
    const valid = await computeMetaSignature(body, secret);
    expect(await verifyMetaSignature(body, valid, '')).toBe(false);
    expect(await verifyMetaSignature(body, valid, 'another-secret')).toBe(false);
  });
});

describe('configuration', () => {
  it('accepts a private key with literal \\n sequences and validates PEM markers', () => {
    const key = '-----BEGIN PRIVATE KEY-----\\nMIIB\\n-----END PRIVATE KEY-----\\n';
    const normalized = normalizePrivateKey(key);
    expect(normalized).toContain('-----BEGIN PRIVATE KEY-----\nMIIB');
    expect(normalizePrivateKey('not-a-key')).toBe('');
    expect(normalizePrivateKey(undefined)).toBe('');
  });

  it('keeps the Facebook pipeline disabled without Meta secrets', () => {
    const env = {
      DB: {} as D1Database,
      FIREBASE_PROJECT_ID: 'balkan-cami',
      FIREBASE_CLIENT_EMAIL: 'svc@example.com',
      FIREBASE_PRIVATE_KEY: '-----BEGIN PRIVATE KEY-----\\nMIIB\\n-----END PRIVATE KEY-----',
      FACEBOOK_NOTIFICATIONS_ENABLED: 'true',
    } as unknown as Env;
    const config = readConfig(env);
    expect(config.firebase.configured).toBe(true);
    expect(config.meta.configured).toBe(false);
    expect(config.notificationsEnabled).toBe(false);
  });

  it('enables notifications only when Meta is fully configured and the flag is true', () => {
    const env = {
      DB: {} as D1Database,
      FIREBASE_PROJECT_ID: 'balkan-cami',
      FIREBASE_CLIENT_EMAIL: 'svc@example.com',
      FIREBASE_PRIVATE_KEY: '-----BEGIN PRIVATE KEY-----\\nMIIB\\n-----END PRIVATE KEY-----',
      META_APP_ID: '1',
      META_APP_SECRET: '2',
      META_PAGE_ID: '3',
      META_PAGE_ACCESS_TOKEN: '4',
      META_VERIFY_TOKEN: '5',
      FACEBOOK_NOTIFICATIONS_ENABLED: 'true',
    } as unknown as Env;
    const config = readConfig(env);
    expect(config.notificationsEnabled).toBe(true);
  });

  it('redacts secrets from error text', () => {
    const message = sanitizeError(
      new Error('GET https://graph.facebook.com/x?access_token=SECRET123 failed'),
    );
    expect(message).not.toContain('SECRET123');
    expect(message).toContain('[redacted]');
  });
});
