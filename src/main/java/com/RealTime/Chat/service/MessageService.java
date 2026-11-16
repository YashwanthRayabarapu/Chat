package com.RealTime.Chat.service;

import com.RealTime.Chat.dto.ChatMessage;
import com.RealTime.Chat.entity.ChatRoom;
import com.RealTime.Chat.entity.Message;
import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.event.MessageCreatedEvent;
import com.RealTime.Chat.model.ChatMessageResponse;
import com.RealTime.Chat.model.MessageType;
import com.RealTime.Chat.repository.ChatRoomRepository;
import com.RealTime.Chat.repository.ChatRoomUserRepository;
import com.RealTime.Chat.repository.MessageRepository;
import com.RealTime.Chat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final ChatRoomRepository chatRoomRepository;
    private final ChatRoomUserRepository chatRoomUserRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public List<ChatMessageResponse> history(UUID roomId, UUID userId, int page, int size) {
        requireMember(roomId, userId);
        if (page < 0 || size < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be positive");
        }

        int boundedSize = Math.min(size, 100);
        return messageRepository.findHistory(roomId, PageRequest.of(page, boundedSize)).stream()
                .map(ChatMessageResponse::from)
                .toList();
    }

    @Transactional
    public ChatMessageResponse sendText(UUID roomId, UUID senderId, String content) {
        if (content == null || content.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be empty");
        }
        requireMember(roomId, senderId);

        ChatRoom room = chatRoomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Message msg = new Message();
        msg.setUuid(UUID.randomUUID().toString());
        msg.setContent(content.trim());
        msg.setType(MessageType.TEXT);
        msg.setTimestamp(LocalDateTime.now());
        msg.setChatRoom(room);
        msg.setSender(sender);
        msg.setSequenceNumber(messageRepository.countByChatRoom_Id(roomId) + 1);
        Message saved = messageRepository.save(msg);

        room.setLastMessage(saved);
        chatRoomRepository.save(room);

        ChatMessageResponse response = ChatMessageResponse.from(saved);
        eventPublisher.publishEvent(new MessageCreatedEvent(roomId, response));
        return response;
    }

    @Transactional
    public Message storeIncomingMessage(ChatMessage dto, UUID authenticatedSenderId) {
        if (dto == null || dto.getChatRoomId() == null || authenticatedSenderId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message is missing a sender or conversation"
            );
        }
        return sendStored(
                dto.getChatRoomId(),
                authenticatedSenderId,
                dto.getContent(),
                dto.getType(),
                dto.getUuid(),
                System.currentTimeMillis()
        );
    }

    @Transactional
    public Message storeIncomingMessage(ChatMessage dto, long kafkaOffSet) {
        if (dto.getChatRoomId() == null || dto.getSenderId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message is missing a sender or conversation");
        }
        return sendStored(
                dto.getChatRoomId(),
                dto.getSenderId(),
                dto.getContent(),
                dto.getType(),
                dto.getUuid(),
                kafkaOffSet
        );
    }

    private Message sendStored(UUID roomId, UUID senderId, String content, String type, String uuid, long sequence) {
        requireMember(roomId, senderId);
        ChatRoom room = chatRoomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Message msg = new Message();
        msg.setUuid(uuid == null ? UUID.randomUUID().toString() : uuid);
        msg.setContent(content);
        msg.setType(MessageType.of(type));
        msg.setTimestamp(LocalDateTime.now());
        msg.setChatRoom(room);
        msg.setSender(sender);
        msg.setSequenceNumber(sequence);
        Message saved = messageRepository.save(msg);
        room.setLastMessage(saved);
        chatRoomRepository.save(room);
        eventPublisher.publishEvent(new MessageCreatedEvent(roomId, ChatMessageResponse.from(saved)));
        return saved;
    }

    private void requireMember(UUID roomId, UUID userId) {
        if (!chatRoomUserRepository.existsByUser_IdAndChatRoom_Id(userId, roomId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not part of this conversation");
        }
    }
}
