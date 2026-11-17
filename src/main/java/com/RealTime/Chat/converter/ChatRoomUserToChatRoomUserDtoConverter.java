package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.ChatRoomUserDTO;
import com.RealTime.Chat.entity.ChatRoomUser;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatRoomUserToChatRoomUserDtoConverter implements Converter<ChatRoomUser, ChatRoomUserDTO> {

    @Override
    public ChatRoomUserDTO convert(final MappingContext<ChatRoomUser, ChatRoomUserDTO> context) {
        final ChatRoomUser src = context.getSource();
        if (src == null) return null;

        final ChatRoomUserDTO dto = context.getDestination() != null ? context.getDestination()
                : new ChatRoomUserDTO();

        dto.setId(src.getId());
        dto.setChatRoomId(src.getChatRoom() != null ? src.getChatRoom().getId() : null);
        dto.setUserId(src.getUser() != null ? src.getUser().getId() : null);
        dto.setJoinedAt(src.getJoinedAt());
        dto.setAdmin(src.isAdmin());
        dto.setMutedUntil(src.getMutedUntil());

        return dto;
    }
}
