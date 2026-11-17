package com.RealTime.Chat.service;

import com.RealTime.Chat.dto.ChatMessage;
import com.RealTime.Chat.entity.ChatRoom;
import com.RealTime.Chat.entity.Message;
import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.event.MessageCreatedEvent;
import com.RealTime.Chat.model.MessageType;
import com.RealTime.Chat.repository.ChatRoomRepository;
import com.RealTime.Chat.repository.ChatRoomUserRepository;
import com.RealTime.Chat.repository.MessageRepository;
import com.RealTime.Chat.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    private final UUID roomId = UUID.randomUUID();
    private final UUID senderId = UUID.randomUUID();
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ChatRoomRepository chatRoomRepository;
    @Mock
    private ChatRoomUserRepository chatRoomUserRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ObjectProvider<OutboxWriter> outboxWriter;
    @Mock
    private RoomSequenceAllocator sequenceAllocator;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @InjectMocks
    private MessageService messageService;

    @Test
    void duplicateUuidReturnsOriginalMessageWithoutAllocatingSequence() {
        final ChatMessage dto = ChatMessage.builder()
                .uuid("client-uuid")
                .chatRoomId(roomId)
                .content("hello")
                .type(MessageType.TEXT.getValue())
                .build();
        final Message original = Message.builder().uuid("client-uuid").build();

        when(chatRoomUserRepository.existsByUser_IdAndChatRoom_Id(senderId, roomId)).thenReturn(true);
        when(messageRepository.findByUuid("client-uuid")).thenReturn(Optional.of(original));

        final Message result = messageService.storeIncomingMessage(dto, senderId);

        assertSame(original, result);
        verify(sequenceAllocator).lockRequest("client-uuid");
        verify(sequenceAllocator, never()).next(any());
        verify(messageRepository, never()).insertIfAbsent(
                any(), any(), any(), any(), any(), any(), any(), anyLong());
        verify(outboxWriter, never()).ifAvailable(any());
        verify(eventPublisher, never()).publishEvent(any(MessageCreatedEvent.class));
    }

    @Test
    void newMessageUsesDatabaseSequenceAndWritesOutboxInSameCall() {
        final OutboxWriter writer = org.mockito.Mockito.mock(OutboxWriter.class);
        doAnswer(invocation -> {
            final Consumer<OutboxWriter> consumer = invocation.getArgument(0);
            consumer.accept(writer);
            return null;
        }).when(outboxWriter).ifAvailable(any());

        final ChatMessage dto = ChatMessage.builder()
                .uuid("new-uuid")
                .chatRoomId(roomId)
                .content("hello")
                .type(MessageType.TEXT.getValue())
                .build();
        final ChatRoom room = ChatRoom.builder().id(roomId).lastSequence(0).build();
        final User sender = User.builder().id(senderId).username("alice").build();
        final Message saved = Message.builder()
                .id(UUID.randomUUID())
                .uuid("new-uuid")
                .chatRoom(room)
                .sender(sender)
                .content("hello")
                .type(MessageType.TEXT)
                .sequenceNumber(7L)
                .timestamp(LocalDateTime.now())
                .build();

        when(chatRoomUserRepository.existsByUser_IdAndChatRoom_Id(senderId, roomId)).thenReturn(true);
        when(chatRoomRepository.findById(roomId)).thenReturn(Optional.of(room));
        when(userRepository.findById(senderId)).thenReturn(Optional.of(sender));
        when(sequenceAllocator.next(roomId)).thenReturn(7L);
        when(messageRepository.insertIfAbsent(any(), eq("new-uuid"), eq(roomId), eq(senderId),
                eq("hello"), eq("Text"), any(), eq(7L))).thenReturn(1);
        when(messageRepository.findById(any())).thenReturn(Optional.of(saved));

        final Message result = messageService.storeIncomingMessage(dto, senderId);

        assertSame(saved, result);
        assertEquals(7L, room.getLastSequence());
        assertSame(saved, room.getLastMessage());
        verify(writer).write(any(), eq(roomId), any());
        verify(eventPublisher).publishEvent(any(MessageCreatedEvent.class));
    }

    @Test
    void findByUuidResponseReturnsTheOriginalMessageForARetry() {
        final ChatRoom room = ChatRoom.builder().id(roomId).build();
        final User sender = User.builder().id(senderId).username("alice").build();
        final Message original = Message.builder()
                .uuid("retry-uuid")
                .chatRoom(room)
                .sender(sender)
                .content("hello")
                .type(MessageType.TEXT)
                .sequenceNumber(12L)
                .timestamp(LocalDateTime.now())
                .build();

        when(messageRepository.findByUuid("retry-uuid")).thenReturn(Optional.of(original));

        final var response = messageService.findByUuidResponse("retry-uuid");

        assertEquals("retry-uuid", response.getUuid());
        assertEquals(12L, response.getSequenceNumber());
    }
}
