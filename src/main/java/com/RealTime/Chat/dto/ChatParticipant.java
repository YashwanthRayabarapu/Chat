package com.RealTime.Chat.dto;

import com.RealTime.Chat.entity.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatParticipant {

    private UUID id;
    private String displayName;
    private String avatarUrl;
    private boolean online;

    public static ChatParticipant fromEntity(final User user) {
        String name = user.getDisplayName();
        if (name == null || name.isBlank()) {
            name = user.getUsername() != null ? user.getUsername() : "User";
        }
        return ChatParticipant.builder()
                .id(user.getId())
                .displayName(name)
                .avatarUrl(user.getAvatarUrl())
                .online(user.isOnline())
                .build();
    }
}
