package com.RealTime.Chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageDTO {
    private UUID id;
    private UUID chatRoomId;
    private UUID senderId;
    private String content;
    private String type;
    private LocalDateTime timestamp;
    private LocalDateTime editedAt;
    private boolean deletedForEveryone;
    private Map<String, Object> metadata;
}