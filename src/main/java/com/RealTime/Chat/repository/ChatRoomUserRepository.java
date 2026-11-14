package com.RealTime.Chat.repository;

import com.RealTime.Chat.entity.ChatRoomUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChatRoomUserRepository extends JpaRepository<ChatRoomUser, Long> {

    @Query("SELECT cru FROM ChatRoomUser cru JOIN FETCH cru.user WHERE cru.chatRoom.id IN :chatRoomIds")
    List<ChatRoomUser> findByChatRoomIds(List<UUID> chatRoomIds);

    boolean existsByUser_IdAndChatRoom_Id(UUID userId, UUID chatRoomId);
}
