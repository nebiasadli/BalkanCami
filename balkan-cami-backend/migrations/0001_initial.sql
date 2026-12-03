-- Balkan Cami notifications schema (Cloudflare D1 / SQLite).
-- Apply with: npx wrangler d1 migrations apply balkan-cami-db --remote

CREATE TABLE IF NOT EXISTS webhook_events (
    id TEXT PRIMARY KEY,                 -- sha256 of the raw body + signature
    object TEXT NOT NULL,
    page_id TEXT,
    event_type TEXT NOT NULL,            -- feed | live_videos | other
    payload TEXT NOT NULL,               -- raw JSON, pruned after 30 days
    received_at TEXT NOT NULL,
    processed_at TEXT,
    status TEXT NOT NULL DEFAULT 'pending' -- pending | processed | ignored | failed
);

CREATE INDEX IF NOT EXISTS idx_webhook_events_status ON webhook_events (status, received_at);
CREATE INDEX IF NOT EXISTS idx_webhook_events_received ON webhook_events (received_at);

CREATE TABLE IF NOT EXISTS notifications (
    id TEXT PRIMARY KEY,                 -- stable event id sent to Android
    event_id TEXT,
    facebook_post_id TEXT,
    facebook_live_video_id TEXT,
    notification_type TEXT NOT NULL,     -- post | live
    title TEXT NOT NULL,
    message TEXT NOT NULL,
    permalink TEXT,
    thumbnail_url TEXT,
    live_status TEXT,                    -- LIVE | ENDED | null
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL,
    published_at TEXT NOT NULL,
    delivery_status TEXT NOT NULL DEFAULT 'pending', -- pending | sending | sent | failed | skipped
    delivery_attempts INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,
    next_attempt_at TEXT
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_notifications_post
    ON notifications (facebook_post_id) WHERE facebook_post_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS idx_notifications_live
    ON notifications (facebook_live_video_id) WHERE facebook_live_video_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_notifications_published ON notifications (published_at DESC);
CREATE INDEX IF NOT EXISTS idx_notifications_delivery ON notifications (delivery_status, next_attempt_at);

CREATE TABLE IF NOT EXISTS delivery_attempts (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    notification_id TEXT NOT NULL,
    attempted_at TEXT NOT NULL,
    status TEXT NOT NULL,                -- sent | retry | failed
    http_status INTEGER,
    error TEXT,
    FOREIGN KEY (notification_id) REFERENCES notifications (id)
);

CREATE INDEX IF NOT EXISTS idx_delivery_attempts_notification
    ON delivery_attempts (notification_id, attempted_at);
