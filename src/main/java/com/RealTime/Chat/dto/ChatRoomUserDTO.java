package com.RealTime.Chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatRoomUserDTO {
    private Long id;
    private Long chatRoomId;
    private Long userId;
    private LocalDateTime joinedAt;
    private boolean isAdmin;
    private LocalDateTime mutedUntil;
}
