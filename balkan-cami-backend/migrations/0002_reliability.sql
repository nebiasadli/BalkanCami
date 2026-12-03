-- Reliability indexes added in 1.3.2.
-- dueNotifications() reclaims stale 'sending' rows by updated_at, so that pair needs an index.
CREATE INDEX IF NOT EXISTS idx_notifications_sending
    ON notifications (delivery_status, updated_at);

CREATE INDEX IF NOT EXISTS idx_webhook_events_replay
    ON webhook_events (status, received_at);
