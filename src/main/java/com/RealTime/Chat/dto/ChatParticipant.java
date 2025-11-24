package com.RealTime.Chat.dto;

import com.RealTime.Chat.entity.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatParticipant {

    private Long id;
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
