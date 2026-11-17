package com.RealTime.Chat.service;

import com.RealTime.Chat.config.KafkaTopics;
import com.RealTime.Chat.model.ChatMessageResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

/**
 * Kafka is the fan-out bus only. The message is already committed to PostgreSQL
 * by the producer, so this listener never writes to the database.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.messaging.mode", havingValue = "kafka")
public class KafkaMessageConsumer {

    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = KafkaTopics.CHAT_MESSAGES,
            groupId = "${app.kafka.consumer-group:chat-node-${HOSTNAME:local}}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void broadcast(final ConsumerRecord<String, String> record) throws Exception {
        final ChatMessageResponse message = objectMapper.readValue(record.value(), ChatMessageResponse.class);
        if (message.getChatRoomId() == null) {
            log.warn("Ignoring broadcast event with no room id at offset {}", record.offset());
            return;
        }

        messagingTemplate.convertAndSend(
                "/topic/chatroom." + message.getChatRoomId(),
                message
        );
        log.debug("Broadcast room {} sequence {} to local subscribers",
                message.getChatRoomId(), message.getSequenceNumber());
    }
}
