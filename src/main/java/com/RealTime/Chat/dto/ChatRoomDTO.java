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
public class ChatRoomDTO {
    private UUID id;
    private String name;
    private boolean isGroupChat;
    private LocalDateTime createdAt;
    private UUID createdById;
    private UUID lastMessageId;
}
