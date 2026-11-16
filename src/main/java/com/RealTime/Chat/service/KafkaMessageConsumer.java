package com.RealTime.Chat.service;

import com.RealTime.Chat.dto.ChatMessage;
import com.RealTime.Chat.entity.Message;
import com.RealTime.Chat.model.ChatMessageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaMessageConsumer {

    private final MessageService messageService;
    private final SimpMessagingTemplate simpMessagingTemplate;

    @KafkaListener(topics = "chat-room", groupId = "chat-server", containerFactory = "kafkaListenerContainerFactory")
    public void consume(ConsumerRecord<Long, ChatMessage> record) {
        ChatMessage dto = record.value();
        long kafkaOffset = record.offset();           // ORDERING NUMBER

        log.info("started Consuming message:{}", dto);
        Message savedMessage = messageService.storeIncomingMessage(dto, kafkaOffset);
        log.info("saved Message in DB");
        // push to websocket subscribers
        UUID roomId = savedMessage.getChatRoom().getId();
        simpMessagingTemplate.convertAndSend(
                "/topic/chatroom." + roomId,
                ChatMessageResponse.from(savedMessage)
        );
    }

}
