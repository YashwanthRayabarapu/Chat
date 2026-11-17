package com.RealTime.Chat.model;

import com.RealTime.Chat.entity.Message;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageResponse {
    private String uuid;
    private UUID chatRoomId;
    private UUID senderId;
    private String senderName;
    private String content;
    private String type;
    private long sequenceNumber;
    private String timestamp;

    public static ChatMessageResponse from(final Message msg) {
        String senderName = "User";
        if (msg.getSender() != null) {
            if (msg.getSender().getDisplayName() != null && !msg.getSender().getDisplayName().isBlank()) {
                senderName = msg.getSender().getDisplayName();
            } else if (msg.getSender().getUsername() != null) {
                senderName = msg.getSender().getUsername();
            }
        }
        return ChatMessageResponse.builder()
                .uuid(msg.getUuid())
                .chatRoomId(msg.getChatRoom().getId())
                .senderId(msg.getSender().getId())
                .senderName(senderName)
                .content(msg.getContent())
                .type(msg.getType() == null ? "Text" : msg.getType().getValue())
                .sequenceNumber(msg.getSequenceNumber())
                .timestamp(msg.getTimestamp() == null ? "" : msg.getTimestamp().toString())
                .build();
    }
}
