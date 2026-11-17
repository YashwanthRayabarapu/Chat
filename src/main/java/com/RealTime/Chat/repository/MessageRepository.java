package com.RealTime.Chat.repository;

import com.RealTime.Chat.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {

    Optional<Message> findByUuid(String uuid);

    @Query("""
            select m from Message m
            join fetch m.sender
            where m.chatRoom.id = :roomId
            order by m.sequenceNumber asc, m.id asc
            """)
    List<Message> findHistory(@Param("roomId") UUID roomId, Pageable pageable);

    @Query("""
            select m from Message m
            join fetch m.sender
            where m.chatRoom.id = :roomId
            and m.sequenceNumber > :afterSeq
            order by m.sequenceNumber asc
            """)
    List<Message> findAfterSequence(@Param("roomId") UUID roomId,
                                    @Param("afterSeq") long afterSeq,
                                    Pageable pageable);

    @Modifying
    @Query(value = """
            INSERT INTO messages (id, uuid, chat_room_id, sender_id, content, type,
                                  created_at, sequence_number, system_message)
            VALUES (:id, :uuid, :roomId, :senderId, :content, :type,
                    :createdAt, :sequenceNumber, FALSE)
            ON CONFLICT (uuid) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id,
                       @Param("uuid") String uuid,
                       @Param("roomId") UUID roomId,
                       @Param("senderId") UUID senderId,
                       @Param("content") String content,
                       @Param("type") String type,
                       @Param("createdAt") LocalDateTime createdAt,
                       @Param("sequenceNumber") long sequenceNumber);
}
