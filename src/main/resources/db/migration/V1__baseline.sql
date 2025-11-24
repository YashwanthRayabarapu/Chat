-- ============================
-- USERS TABLE
-- ============================
CREATE TABLE IF NOT EXISTS users (
                                     id BIGSERIAL PRIMARY KEY,
                                     username VARCHAR(255) UNIQUE NOT NULL,
    display_name VARCHAR(255),
    phoneNumber VARCHAR(255),
    avatar_url VARCHAR(255),
    status_message VARCHAR(255),
    last_seen_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT NOW()
    );

-- ============================
-- CHAT ROOMS
-- ============================
CREATE TABLE IF NOT EXISTS chat_rooms (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255),
    is_group_chat BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT NOW(),
    created_by BIGINT NOT NULL REFERENCES users(id) ON DELETE SET NULL,
    last_message_id BIGINT  -- remove FK constraint
    );

-- ============================
-- MESSAGES
-- ============================
CREATE TABLE IF NOT EXISTS messages (
                                        id BIGSERIAL PRIMARY KEY,
                                        chat_room_id BIGINT NOT NULL REFERENCES chat_rooms(id) ON DELETE CASCADE,
    sender_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content TEXT,
    type VARCHAR(50) NOT NULL DEFAULT 'text',
    created_at TIMESTAMP DEFAULT NOW(),
    edited_at TIMESTAMP,
    deleted_for_everyone BOOLEAN DEFAULT FALSE,
    metadata JSONB
    );

-- ============================
-- CHAT ROOM USERS (MANY-TO-MANY)
-- ============================
CREATE TABLE IF NOT EXISTS chat_room_users (
    id BIGSERIAL PRIMARY KEY,
    chat_room_id BIGINT NOT NULL REFERENCES chat_rooms(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    joined_at TIMESTAMP DEFAULT NOW(),
    is_admin BOOLEAN DEFAULT FALSE,
    muted_until TIMESTAMP,
    UNIQUE(chat_room_id, user_id)
    );

-- ============================
-- MESSAGE STATUS (delivered/read ticks)
-- ============================
CREATE TABLE IF NOT EXISTS message_status (
                                              id BIGSERIAL PRIMARY KEY,
                                              message_id BIGINT NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    message_delivery_status TIMESTAMP,
    read_at TIMESTAMP,
    UNIQUE(message_id, user_id)
    );

-- ============================
-- MESSAGE VISIBILITY (delete for me)
-- ============================
CREATE TABLE IF NOT EXISTS message_user_visibility (
                                                       id BIGSERIAL PRIMARY KEY,
                                                       message_id BIGINT NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    deleted_at TIMESTAMP,
    UNIQUE(message_id, user_id)
    );

-- ============================
-- INDEXES
-- ============================
CREATE INDEX IF NOT EXISTS idx_messages_chatroom_time ON messages(chat_room_id, created_at);
CREATE INDEX IF NOT EXISTS idx_chat_room_users_user ON chat_room_users(user_id);
CREATE INDEX IF NOT EXISTS idx_chat_room_users_room ON chat_room_users(chat_room_id);
CREATE INDEX IF NOT EXISTS idx_message_status_user ON message_status(user_id);
CREATE INDEX IF NOT EXISTS idx_message_status_message ON message_status(message_id);
