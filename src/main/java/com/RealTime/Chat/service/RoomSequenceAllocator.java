package com.RealTime.Chat.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Allocates strictly increasing, per-room sequence numbers inside the caller's
 * transaction. The increment is rolled back together with the message insert.
 */
@Component
@RequiredArgsConstructor
public class RoomSequenceAllocator {

    private final JdbcTemplate jdbcTemplate;

    public long next(UUID roomId) {
        Long value = jdbcTemplate.queryForObject("""
                        UPDATE chat_rooms
                        SET last_sequence = last_sequence + 1
                        WHERE id = ?
                        RETURNING last_sequence
                        """, Long.class, roomId);
        if (value == null) {
            throw new IllegalStateException("Conversation not found while allocating a sequence: " + roomId);
        }
        return value;
    }

    /**
     * Serialises concurrent retries that carry the same uuid. Without this,
     * two requests with the same uuid could both allocate a sequence number
     * before one of them loses the unique-index race, leaving a permanent gap.
     */
    public void lockRequest(String uuid) {
        jdbcTemplate.queryForObject(
                "SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtext(?)::bigint)) AS requested",
                Integer.class, uuid);
    }
}
