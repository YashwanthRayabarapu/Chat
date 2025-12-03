package com.RealTime.Chat.model;

import com.RealTime.Chat.entity.Message;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class ChatMessageResponse {
    private String uuid;
    private UUID chatRoomId;
    private UUID senderId;
    private String content;
    private String type;
    private long sequenceNumber;      // ORDERING
    private String timestamp;

    public static ChatMessageResponse from(Message msg) {
        return ChatMessageResponse.builder()
                .uuid(msg.getUuid())
                .chatRoomId(msg.getChatRoom().getId())
                .senderId(msg.getSender().getId())
                .content(msg.getContent())
                .type(msg.getType().getValue())
                .sequenceNumber(msg.getSequenceNumber())
                .timestamp(msg.getTimestamp().toString())
                .build();
    }
}
