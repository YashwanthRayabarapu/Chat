package com.RealTime.Chat.service;

import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PresenceService {

    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public void setOnline(final UUID userId, final boolean online) {
        final User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setOnline(online);
        user.setLastSeenAt(LocalDateTime.now());
        userRepository.save(user);
        messagingTemplate.convertAndSend("/topic/presence", Map.of(
                "userId", userId,
                "online", online,
                "lastSeenAt", user.getLastSeenAt().toString()
        ));
    }
}
