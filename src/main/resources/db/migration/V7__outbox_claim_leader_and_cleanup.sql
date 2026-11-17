-- Support claim-based outbox publishing (no transaction held during Kafka I/O),
-- a database-backed singleton leader lock, and bounded table growth.

ALTER TABLE outbox_events
    ADD COLUMN IF NOT EXISTS locked_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS locked_by VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_outbox_stale_locks
    ON outbox_events (locked_at)
    WHERE published_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_outbox_published_at
    ON outbox_events (published_at);

CREATE TABLE IF NOT EXISTS outbox_relay_lock (
    id INTEGER PRIMARY KEY,
    locked_by VARCHAR(255),
    locked_until TIMESTAMPTZ
);

INSERT INTO outbox_relay_lock (id, locked_by, locked_until)
VALUES (1, NULL, NULL)
ON CONFLICT (id) DO NOTHING;
