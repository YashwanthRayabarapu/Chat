package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.ChatRoomDTO;
import com.RealTime.Chat.entity.ChatRoom;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatRoomToChatRoomDtoConverter implements Converter<ChatRoom, ChatRoomDTO> {

    @Override
    public ChatRoomDTO convert(final MappingContext<ChatRoom, ChatRoomDTO> context) {
        final ChatRoom src = context.getSource();
        if (src == null) return null;

        final var dto = context.getDestination() != null ? context.getDestination()
                : new ChatRoomDTO();
        dto.setId(src.getId());
        dto.setName(src.getName());
        dto.setGroupChat(src.isGroupChat());
        dto.setCreatedAt(src.getCreatedAt());
        if (src.getCreatedBy() != null) {
            dto.setCreatedById(src.getCreatedBy().getId());
        }

        if (src.getLastMessage() != null) {
            dto.setLastMessageId(src.getLastMessage().getId());
        }
        return dto;
    }
}
