package com.RealTime.Chat.repository;

import com.RealTime.Chat.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {

    long countByChatRoom_Id(UUID chatRoomId);

    @Query("""
            select m from Message m
            join fetch m.sender
            where m.chatRoom.id = :roomId
            order by m.timestamp asc, m.id asc
            """)
    List<Message> findHistory(@Param("roomId") UUID roomId, Pageable pageable);
}
