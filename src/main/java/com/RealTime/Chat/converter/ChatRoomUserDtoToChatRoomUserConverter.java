package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.ChatRoomUserDTO;
import com.RealTime.Chat.entity.ChatRoomUser;
import com.RealTime.Chat.repository.ChatRoomRepository;
import com.RealTime.Chat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatRoomUserDtoToChatRoomUserConverter implements Converter<ChatRoomUserDTO, ChatRoomUser> {

    private final UserRepository userRepository;
    private final ChatRoomRepository chatRoomRepository;

    @Override
    public ChatRoomUser convert(final MappingContext<ChatRoomUserDTO, ChatRoomUser> mappingContext) {
        final ChatRoomUserDTO src = mappingContext.getSource();
        if (src == null) return null;

        final var entity = mappingContext.getDestination() != null ? mappingContext.getDestination()
                : new ChatRoomUser();
        entity.setId(src.getId());
        if (src.getChatRoomId() != null) {
            chatRoomRepository.findById(src.getChatRoomId()).ifPresent(entity::setChatRoom);
        }
        if (src.getUserId() != null) {
            userRepository.findById(src.getUserId()).ifPresent(entity::setUser);
        }
        entity.setJoinedAt(src.getJoinedAt());
        entity.setAdmin(src.isAdmin());
        entity.setMutedUntil(src.getMutedUntil());

        return entity;
    }
}
