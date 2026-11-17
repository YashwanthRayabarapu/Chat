package com.RealTime.Chat.controller;

import com.RealTime.Chat.dto.ChatMessage;
import com.RealTime.Chat.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatController {

    private final MessageService messageService;

    @MessageMapping("/chat.send")
    public void receiveMessage(ChatMessage message, Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }

        final UUID authenticatedSenderId;
        try {
            authenticatedSenderId = UUID.fromString(principal.getName());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid authenticated user");
        }

        if (message == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message body is required");
        }
        if (message.getUuid() == null) {
            message.setUuid(UUID.randomUUID().toString());
        }

        // Ignore any senderId supplied by the client. The sender is derived from
        // the authenticated STOMP Principal established during CONNECT.
        try {
            messageService.storeIncomingMessage(message, authenticatedSenderId);
        } catch (MessageService.DuplicateMessageException ex) {
            // The original message already committed and was broadcast by the
            // winning request; return its saved form instead of an ERROR frame.
            log.info("Duplicate STOMP message {} ignored", message.getUuid());
            messageService.findByUuidResponse(message.getUuid());
        }
    }
}
