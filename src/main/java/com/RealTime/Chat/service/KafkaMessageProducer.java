package com.RealTime.Chat.service;


import com.RealTime.Chat.dto.ChatMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaMessageProducer {
    private final KafkaTemplate<String, ChatMessage> kafkaTemplate;

    public void publishMessage(ChatMessage messageDto) {
        log.info("Received Message:{}", messageDto);
        String topic = "chat-room";

        if (messageDto.getUuid() == null) {
            messageDto.setUuid(UUID.randomUUID().toString());
        }

        CompletableFuture<SendResult<String, ChatMessage>> future =
                kafkaTemplate.send(topic, messageDto.getChatRoomId().toString(), messageDto);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to send message to Kafka", ex);
            } else {
                log.info("Message sent to topic: {}, offset:{}, partition:{}",
                        topic,
                        result.getRecordMetadata().offset(),
                        result.getRecordMetadata().partition());
            }
        });
    }
}
