-- JPA stores MessageType using EnumType.STRING, so database values must match
-- enum identifiers (TEXT, IMAGE, VIDEO, FILE, GIF, STICKER).
UPDATE messages
SET type = CASE LOWER(type)
    WHEN 'text' THEN 'TEXT'
    WHEN 'image' THEN 'IMAGE'
    WHEN 'video' THEN 'VIDEO'
    WHEN 'file' THEN 'FILE'
    WHEN 'gif' THEN 'GIF'
    WHEN 'sticker' THEN 'STICKER'
    ELSE 'TEXT'
END
WHERE type IS NULL
   OR type NOT IN ('TEXT', 'IMAGE', 'VIDEO', 'FILE', 'GIF', 'STICKER');
