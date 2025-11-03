package com.RealTime.Chat.controller;

import com.RealTime.Chat.dto.ChatMessage;
import com.RealTime.Chat.service.MessageService;
import com.RealTime.Chat.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class ChatController {

    private final MessageService messageService;
    private final NotificationService notificationService;

    @MessageMapping("/sendMessage")     // /app/sendMessage
    @SendTo("/topic/public")            // broadcast to all subscribers
    public ChatMessage sendMessage(ChatMessage message) {

        messageService.saveMessage(message);

        notificationService.notifyAll("New message from " + message.getSender());
        return message;
    }
}
