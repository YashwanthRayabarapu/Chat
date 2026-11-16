package com.RealTime.Chat.event;

import com.RealTime.Chat.model.ChatMessageResponse;

import java.util.UUID;

public record MessageCreatedEvent(UUID roomId, ChatMessageResponse message) {
}
