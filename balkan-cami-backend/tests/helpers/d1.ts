/**
 * A real SQLite-backed D1 stand-in for tests.
 *
 * The production behaviour that matters here is SQL: unique indexes, partial indexes, `INSERT OR
 * IGNORE` and date comparisons. A hand-written object mock would not catch those, so the same
 * migration files that run on D1 are executed in Node's built-in SQLite.
 */
import { readFileSync } from 'node:fs';
import { DatabaseSync } from 'node:sqlite';

const MIGRATIONS = ['0001_initial.sql', '0002_reliability.sql'];

export interface TestDatabase {
  d1: D1Database;
  raw: DatabaseSync;
}

export function createTestDatabase(): TestDatabase {
  const raw = new DatabaseSync(':memory:');
  for (const name of MIGRATIONS) {
    const sql = readFileSync(new URL(`../../migrations/${name}`, import.meta.url), 'utf8');
    raw.exec(sql);
  }

  const d1 = {
    prepare(sql: string) {
      const statement = raw.prepare(sql);
      return {
        bind(...params: unknown[]) {
          return {
            async run() {
              const result = statement.run(...params);
              return { success: true, meta: { changes: result.changes } };
            },
            async all<T>() {
              return { results: statement.all(...params) as T[] };
            },
            async first<T>() {
              return (statement.get(...params) as T | undefined) ?? null;
            },
          };
        },
      };
    },
  } as unknown as D1Database;

  return { d1, raw };
}

/** Reads a row straight from SQLite, bypassing the D1 shim. */
export function row<T>(db: TestDatabase, sql: string, ...params: unknown[]): T | undefined {
  return db.raw.prepare(sql).get(...params) as T | undefined;
}

export function rows<T>(db: TestDatabase, sql: string, ...params: unknown[]): T[] {
  return db.raw.prepare(sql).all(...params) as T[];
}
