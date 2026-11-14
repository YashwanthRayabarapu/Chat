package com.RealTime.Chat.controller;

import com.RealTime.Chat.dto.ChatMessage;
import com.RealTime.Chat.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class ChatController {

    private final MessageService messageService;

    @MessageMapping("/chat.send")
    public void receiveMessage(ChatMessage message) {
        if (message.getUuid() == null) {
            message.setUuid(UUID.randomUUID().toString());
        }
        messageService.storeIncomingMessage(message, System.currentTimeMillis());
    }
}
