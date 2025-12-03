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

    public static ChatParticipant fromEntity(User user) {
        return ChatParticipant.builder()
                .id(user.getId())
                .displayName(user.getDisplayName())
                .avatarUrl(user.getAvatarUrl())
                .build();
    }
}
