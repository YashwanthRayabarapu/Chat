package com.RealTime.Chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageDTO {
    private Long id;
    private Long chatRoomId;
    private Long senderId;
    private String content;
    private String type;
    private LocalDateTime timestamp;
    private LocalDateTime editedAt;
    private boolean deletedForEveryone;
    private Map<String, Object> metadata;
}