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

    public LightweightChatRoomDto(final UUID chatRoomId, final String name, final boolean isGroupChat, final LocalDateTime createdAt,
                                  final UUID lastMessageId, final String lastMessageContent, final LocalDateTime lastMessageTime) {
        this.chatRoomId = chatRoomId;
        this.name = name;
        this.isGroupChat = isGroupChat;
        this.createdAt = createdAt;
        this.lastMessageId = lastMessageId;
        this.lastMessageContent = lastMessageContent;
        this.lastMessageTime = lastMessageTime;
    }
}
