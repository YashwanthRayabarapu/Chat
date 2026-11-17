-- Normalise message sequences, add a durable outbox and the indexes needed for
-- sequence-based fan-out and gap recovery. Existing V1-V5 migrations stay untouched.

-- ---------------------------------------------------------------------------
-- 1. Backfill client/request ids and per-room sequences.
--    The existing data mixes count()+1, epoch millis and Kafka offsets, so all
--    sequence numbers are replaced with a clean 1..N range per room.
-- ---------------------------------------------------------------------------
UPDATE messages
SET uuid = gen_random_uuid()::text
WHERE uuid IS NULL;

UPDATE messages m
SET sequence_number = ranked.sequence_number
FROM (
    SELECT id,
           row_number() OVER (
               PARTITION BY chat_room_id
               ORDER BY created_at NULLS LAST, id
           ) AS sequence_number
    FROM messages
) ranked
WHERE ranked.id = m.id;

ALTER TABLE messages
    ALTER COLUMN uuid SET NOT NULL,
    ALTER COLUMN sequence_number SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_messages_room_sequence
    ON messages (chat_room_id, sequence_number);

CREATE INDEX IF NOT EXISTS idx_messages_room_sequence_desc
    ON messages (chat_room_id, sequence_number DESC);

-- ---------------------------------------------------------------------------
-- 2. Atomic per-room counter. The counter is incremented in the same
--    transaction as the message insert and the outbox row, so a rollback also
--    rolls the counter back.
-- ---------------------------------------------------------------------------
ALTER TABLE chat_rooms
    ADD COLUMN IF NOT EXISTS last_sequence BIGINT NOT NULL DEFAULT 0;

UPDATE chat_rooms cr
SET last_sequence = COALESCE((
    SELECT MAX(m.sequence_number)
    FROM messages m
    WHERE m.chat_room_id = cr.id
), 0);

-- ---------------------------------------------------------------------------
-- 3. Transactional outbox. The relay publishes unpublished rows to Kafka and
--    marks them as published only after the broker acknowledges them.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS outbox_events (
    id BIGSERIAL PRIMARY KEY,
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id UUID NOT NULL,
    topic VARCHAR(255) NOT NULL,
    partition_key VARCHAR(255) NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    published_at TIMESTAMPTZ,
    attempts INTEGER NOT NULL DEFAULT 0,
    last_error TEXT
);

CREATE INDEX IF NOT EXISTS idx_outbox_unpublished
    ON outbox_events (id)
    WHERE published_at IS NULL;
