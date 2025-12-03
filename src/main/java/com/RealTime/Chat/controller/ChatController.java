package com.RealTime.Chat.controller;

import com.RealTime.Chat.dto.ChatMessage;
import com.RealTime.Chat.service.KafkaMessageProducer;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class ChatController {

    private final KafkaMessageProducer producer;

    @MessageMapping("/chat.send")
    public void receiveMessage(ChatMessage message) {
        if (message.getUuid() == null) {
            message.setUuid(UUID.randomUUID().toString());
        }

        message.setMetadata(
                message.getMetadata() == null ? new HashMap<>() : message.getMetadata()
        );

        message.getMetadata().put("receivedAtServer", LocalDateTime.now().toString());

        producer.publishMessage(message);
    }
}
