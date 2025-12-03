package com.RealTime.Chat.repository;

import com.RealTime.Chat.entity.Friend;
import com.RealTime.Chat.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FriendRepository extends JpaRepository<Friend, UUID> {

    boolean existsByUserAndFriend(User user, User friend);

    List<Friend> findByUser(User user);
}
