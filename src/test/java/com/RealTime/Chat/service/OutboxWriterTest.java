package com.RealTime.Chat.service;

import com.RealTime.Chat.config.KafkaTopics;
import com.RealTime.Chat.entity.OutboxEvent;
import com.RealTime.Chat.model.ChatMessageResponse;
import com.RealTime.Chat.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OutboxWriterTest {

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @InjectMocks
    private OutboxWriter outboxWriter;

    @Test
    void payloadCarriesRoomAsPartitionKeyAndSequenceForClientSorting() {
        final UUID roomId = UUID.randomUUID();
        final UUID messageId = UUID.randomUUID();
        final ChatMessageResponse response = ChatMessageResponse.builder()
                .uuid("uuid-1")
                .chatRoomId(roomId)
                .sequenceNumber(41L)
                .content("hello")
                .type("Text")
                .build();

        outboxWriter.write(messageId, roomId, response);

        final ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxEventRepository).save(captor.capture());
        final OutboxEvent event = captor.getValue();
        assertEquals(KafkaTopics.CHAT_MESSAGES, event.getTopic());
        assertEquals(roomId.toString(), event.getPartitionKey());
        assertEquals(messageId, event.getAggregateId());
        assertEquals("MESSAGE", event.getAggregateType());
        assertEquals(41L, event.getPayload().get("sequenceNumber"));
        assertEquals(roomId.toString(), event.getPayload().get("chatRoomId"));
    }
}
