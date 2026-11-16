-- Align the privacy and message-status mappings with the current JPA entities.
-- Existing V1-V4 migrations are intentionally left unchanged.

CREATE TABLE IF NOT EXISTS user_privacy_settings (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    avatar_visibility VARCHAR(255),
    last_seen_visibility VARCHAR(255),
    status_visibility VARCHAR(255),
    online_visibility VARCHAR(255),
    read_receipts_enabled BOOLEAN NOT NULL DEFAULT FALSE
);

-- A blocked user is a User UUID. The collection owner is the privacy-settings row.
CREATE TABLE IF NOT EXISTS blocked_users (
    privacy_settings_id BIGINT NOT NULL
        REFERENCES user_privacy_settings(id) ON DELETE CASCADE,
    blocked_user_id UUID NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,
    PRIMARY KEY (privacy_settings_id, blocked_user_id)
);

ALTER TABLE message_status
    ADD COLUMN IF NOT EXISTS delivered_at TIMESTAMP;

ALTER TABLE message_status
    ADD COLUMN IF NOT EXISTS state VARCHAR(255);

-- Preserve legacy delivery timestamps stored by V1.
UPDATE message_status
SET delivered_at = message_delivery_status
WHERE delivered_at IS NULL
  AND message_delivery_status IS NOT NULL;

-- Match the uniqueness declared by the User and Message entities.
CREATE UNIQUE INDEX IF NOT EXISTS ux_users_phone_number
    ON users (phone_number);

CREATE UNIQUE INDEX IF NOT EXISTS ux_messages_uuid
    ON messages (uuid);
