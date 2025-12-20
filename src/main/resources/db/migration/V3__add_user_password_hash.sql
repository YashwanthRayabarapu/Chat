-- Add password_hash column for credential storage (BCrypt hashed).
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255);


