package com.RealTime.Chat.service;

import com.RealTime.Chat.entity.ChatRoom;
import com.RealTime.Chat.entity.Message;
import com.RealTime.Chat.entity.User;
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
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageHistoryAfterTest {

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
    void afterSeqReturnsOnlyNewerMessagesInSequenceOrder() {
        final UUID roomId = UUID.randomUUID();
        final UUID userId = UUID.randomUUID();
        final ChatRoom room = ChatRoom.builder().id(roomId).build();
        final User sender = User.builder().id(userId).username("alice").build();
        final Message message = Message.builder()
                .uuid("uuid-42")
                .chatRoom(room)
                .sender(sender)
                .content("next")
                .type(MessageType.TEXT)
                .sequenceNumber(42L)
                .timestamp(LocalDateTime.now())
                .build();

        when(chatRoomUserRepository.existsByUser_IdAndChatRoom_Id(userId, roomId)).thenReturn(true);
        when(messageRepository.findAfterSequence(roomId, 41L, PageRequest.of(0, 50)))
                .thenReturn(List.of(message));

        final var result = messageService.historyAfter(roomId, userId, 41L, 50);

        assertEquals(1, result.size());
        assertEquals(42L, result.get(0).getSequenceNumber());
        verify(messageRepository).findAfterSequence(roomId, 41L, PageRequest.of(0, 50));
    }
}
