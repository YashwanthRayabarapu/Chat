package com.RealTime.Chat.repository;

import com.RealTime.Chat.entity.ChatRoomUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChatRoomUserRepository extends JpaRepository<ChatRoomUser, UUID> {

    @Query(value = "SELECT cru FROM ChatRoomUser cru WHERE cru.chatRoom.id IN :chatRoomIds")
    List<ChatRoomUser> findByChatRoomIds(List<UUID> chatRoomIds);

    boolean existsByUserIdAndChatRoomId(UUID userId, UUID chatRoomId);
}
