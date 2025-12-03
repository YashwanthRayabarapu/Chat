package com.RealTime.Chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatRoomUserDTO {
    private Long id;
    private UUID chatRoomId;
    private UUID userId;
    private LocalDateTime joinedAt;
    private boolean isAdmin;
    private LocalDateTime mutedUntil;
}
