package com.RealTime.Chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LightweightChatRoomDto {
    private UUID chatRoomId;
    private String name;
    private boolean isGroupChat;
    private LocalDateTime createdAt;

    private UUID lastMessageId;
    private String lastMessageContent;
    private LocalDateTime lastMessageTime;

    private List<ChatParticipant> participants;

    public LightweightChatRoomDto(UUID chatRoomId, String name, boolean isGroupChat, LocalDateTime createdAt,
                                  UUID lastMessageId, String lastMessageContent, LocalDateTime lastMessageTime) {
        this.chatRoomId = chatRoomId;
        this.name = name;
        this.isGroupChat = isGroupChat;
        this.createdAt = createdAt;
        this.lastMessageId = lastMessageId;
        this.lastMessageContent = lastMessageContent;
        this.lastMessageTime = lastMessageTime;
    }
}
