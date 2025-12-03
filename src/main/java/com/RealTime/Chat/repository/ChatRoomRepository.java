package com.RealTime.Chat.repository;

import com.RealTime.Chat.dto.LightweightChatRoomDto;
import com.RealTime.Chat.entity.ChatRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChatRoomRepository extends JpaRepository<ChatRoom, UUID> {

    @Query(value = """
            select cr.* 
            from chat_rooms cr
            join chat_room_users cru1 on cru1.chat_room_id = cr.id 
            join chat_room_users cru2 on cru2.chat_room_id = cr.id 
            where cr.is_group_chat = FALSE 
            AND cru1.user_id = :currentUserId 
            AND cru2.user_id = :friendId
            """, nativeQuery = true
    )
    Optional<ChatRoom> checkIfRoomAlreadyExists(UUID currentUserId, UUID friendId);


    @Query(value = "SELECT " +
            "cr.id AS chat_room_id," +
            "cr.name," +
            "cr.is_group_chat," +
            "cr.created_at," +
            "lm.id AS last_message_id," +
            "lm.content AS last_message," +
            "lm.timestamp AS last_message_time " +
            "FROM chat_rooms cr " +
            "JOIN chat_room_users cru ON cru.chat_room_id = cr.id " +
            "LEFT JOIN messages lm ON lm.id = cr.last_message_id " +
            "WHERE cru.user_id = :currentUserId " +
            "ORDER BY lm.timestamp DESC NULLS LAST", nativeQuery = true)
    List<LightweightChatRoomDto> findChatRoomsByUserId(UUID currentUserId);
}
