package com.RealTime.Chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessage {
    private String uuid;          // generated on client or server
    private UUID senderId;
    private String content;
    private String type;
    private UUID chatRoomId;
    private Map<String, Object> metadata;
}
