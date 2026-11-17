package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.ChatRoomDTO;
import com.RealTime.Chat.entity.ChatRoom;
import com.RealTime.Chat.repository.MessageRepository;
import com.RealTime.Chat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatRoomDtoToChatRoomConverter implements Converter<ChatRoomDTO, ChatRoom> {

    private final UserRepository userRepository;
    private final MessageRepository messageRepository;


    @Override
    public ChatRoom convert(final MappingContext<ChatRoomDTO, ChatRoom> mappingContext) {
        final ChatRoomDTO src = mappingContext.getSource();
        if (src == null) return null;

        final var entity = mappingContext.getDestination() != null ? mappingContext.getDestination()
                : new ChatRoom();
        entity.setId(src.getId());
        entity.setName(src.getName());
        entity.setGroupChat(src.isGroupChat());
        entity.setCreatedAt(src.getCreatedAt());
        if (src.getCreatedById() != null) {
            userRepository.findById(src.getCreatedById()).ifPresent(entity::setCreatedBy);
        }

        if (src.getLastMessageId() != null) {
            messageRepository.findById(src.getLastMessageId()).ifPresent(entity::setLastMessage);
        }

        return entity;
    }
}
