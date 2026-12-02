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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageService {

    private static final int MAX_PAGE_SIZE = 100;

    private final MessageRepository messageRepository;
    private final ChatRoomRepository chatRoomRepository;
    private final ChatRoomUserRepository chatRoomUserRepository;
    private final UserRepository userRepository;
    private final ObjectProvider<OutboxWriter> outboxWriter;
    private final RoomSequenceAllocator sequenceAllocator;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public List<ChatMessageResponse> history(final UUID roomId, final UUID userId, final int page, final int size) {
        requireMember(roomId, userId);
        if (page < 0 || size < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be positive");
        }

        return messageRepository.findHistory(roomId, PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE))).stream()
                .map(ChatMessageResponse::from)
                .toList();
    }

    @Transactional
    public List<ChatMessageResponse> historyAfter(final UUID roomId, final UUID userId, final long afterSeq, final int limit) {
        requireMember(roomId, userId);
        if (afterSeq < 0 || limit < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "afterSeq must be non-negative and limit must be positive");
        }

        return messageRepository
                .findAfterSequence(roomId, afterSeq, PageRequest.of(0, Math.min(limit, MAX_PAGE_SIZE))).stream()
                .map(ChatMessageResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ChatMessageResponse findByUuidResponse(final String uuid) {
        return messageRepository.findByUuid(uuid)
                .map(ChatMessageResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
    }

    @Transactional(readOnly = true)
    public ChatMessageResponse findByUuidResponse(final String uuid, final UUID roomId, final UUID userId) {
        requireMember(roomId, userId);
        return messageRepository.findByUuid(uuid)
                .filter(message -> roomId.equals(message.getChatRoom().getId())
                        && userId.equals(message.getSender().getId()))
                .map(ChatMessageResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Message UUID is already in use"));
    }

    @Transactional
    public ChatMessageResponse sendText(final UUID roomId, final UUID senderId, final String content) {
        return sendText(roomId, senderId, content, UUID.randomUUID().toString());
    }

    @Transactional
    public ChatMessageResponse sendText(final UUID roomId, final UUID senderId, final String content, final String uuid) {
        if (content == null || content.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be empty");
        }
        final ChatMessage message = ChatMessage.builder()
                .chatRoomId(roomId)
                .content(content.trim())
                .type(MessageType.TEXT.getValue())
                .uuid(uuid == null ? UUID.randomUUID().toString() : uuid)
                .build();
        return ChatMessageResponse.from(storeIncomingMessage(message, senderId));
    }

    @Transactional
    public Message storeIncomingMessage(final ChatMessage dto, final UUID authenticatedSenderId) {
        if (dto == null || dto.getChatRoomId() == null || authenticatedSenderId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message is missing a sender or conversation"
            );
        }

        final String uuid = dto.getUuid() == null ? UUID.randomUUID().toString() : dto.getUuid();
        final Message message = sendStored(
                dto.getChatRoomId(),
                authenticatedSenderId,
                dto.getContent(),
                dto.getType(),
                uuid
        );
        return message;
    }

    private Message sendStored(final UUID roomId, final UUID senderId, final String content, final String type, final String uuid) {
        requireMember(roomId, senderId);

        // Serialise retries with the same uuid before touching the counter, so a
        // duplicate request returns the original message without burning a number.
        sequenceAllocator.lockRequest(uuid);
        final Optional<Message> existing = messageRepository.findByUuid(uuid);
        if (existing.isPresent()) {
            final Message previous = existing.get();
            if (!roomId.equals(previous.getChatRoom().getId())
                    || !senderId.equals(previous.getSender().getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Message UUID is already in use");
            }
            return previous;
        }

        final ChatRoom room = chatRoomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));
        final User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        final long sequence = sequenceAllocator.next(roomId);
        final LocalDateTime createdAt = LocalDateTime.now();
        final UUID id = UUID.randomUUID();
        final MessageType messageType = MessageType.of(type);

        final int inserted = messageRepository.insertIfAbsent(
                id, uuid, roomId, senderId, content, messageType.name(), createdAt, sequence);

        if (inserted == 0) {
            // Another transaction won the uuid race. Roll back this transaction's
            // counter increment by signalling failure to the caller's proxy.
            throw new DuplicateMessageException(uuid);
        }

        final Message saved = messageRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Inserted message could not be reloaded: " + id));
        room.setLastMessage(saved);
        room.setLastSequence(sequence);
        chatRoomRepository.save(room);

        final ChatMessageResponse response = ChatMessageResponse.from(saved);
        outboxWriter.ifAvailable(writer -> writer.write(id, roomId, response));

        // Active only in local mode; in kafka mode the broadcast comes from the
        // outbox relay via Kafka.
        eventPublisher.publishEvent(new MessageCreatedEvent(roomId, response));
        return saved;
    }

    private void requireMember(final UUID roomId, final UUID userId) {
        if (!chatRoomUserRepository.existsByUser_IdAndChatRoom_Id(userId, roomId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not part of this conversation");
        }
    }

    /**
     * Internal signal used when a concurrent request inserts the same uuid first.
     * It is deliberately not caught in this bean so the outer transaction rolls
     * back and releases its sequence increment.
     */
    public static class DuplicateMessageException extends RuntimeException {
        public DuplicateMessageException(final String uuid) {
            super("Message was already inserted concurrently: " + uuid);
        }
    }
}
