package com.RealTime.Chat.service;

import com.RealTime.Chat.config.KafkaTopics;
import com.RealTime.Chat.entity.OutboxEvent;
import com.RealTime.Chat.model.ChatMessageResponse;
import com.RealTime.Chat.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Writes the broadcast event into the same transaction as the message insert.
 * Only present in kafka mode so local deployments do not accumulate outbox rows.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.messaging.mode", havingValue = "kafka")
public class OutboxWriter {

    private final OutboxEventRepository outboxEventRepository;

    public void write(final UUID messageId, final UUID roomId, final ChatMessageResponse response) {
        outboxEventRepository.save(OutboxEvent.builder()
                .aggregateType("MESSAGE")
                .aggregateId(messageId)
                .topic(KafkaTopics.CHAT_MESSAGES)
                .partitionKey(roomId.toString())
                .payload(toPayload(response))
                .createdAt(OffsetDateTime.now())
                .attempts(0)
                .build());
    }

    private Map<String, Object> toPayload(final ChatMessageResponse response) {
        final Map<String, Object> payload = new HashMap<>();
        payload.put("uuid", response.getUuid());
        payload.put("chatRoomId", response.getChatRoomId() == null ? null : response.getChatRoomId().toString());
        payload.put("senderId", response.getSenderId() == null ? null : response.getSenderId().toString());
        payload.put("senderName", response.getSenderName());
        payload.put("content", response.getContent());
        payload.put("type", response.getType());
        payload.put("sequenceNumber", response.getSequenceNumber());
        payload.put("timestamp", response.getTimestamp());
        return payload;
    }
}
