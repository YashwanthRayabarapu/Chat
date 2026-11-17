package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.MessageDTO;
import com.RealTime.Chat.entity.Message;
import com.RealTime.Chat.model.MessageType;
import com.RealTime.Chat.repository.ChatRoomRepository;
import com.RealTime.Chat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageDtoToMessageConverter implements Converter<MessageDTO, Message> {

    private final ChatRoomRepository chatRoomRepository;
    private final UserRepository userRepository;

    @Override
    public Message convert(final MappingContext<MessageDTO, Message> mappingContext) {
        final MessageDTO src = mappingContext.getSource();
        if (src == null) return null;

        final var entity = mappingContext.getDestination() != null ? mappingContext.getDestination()
                : new Message();
        entity.setId(src.getId());
        if (src.getChatRoomId() != null) {
            chatRoomRepository.findById(src.getChatRoomId()).ifPresent(entity::setChatRoom);
        }

        if (src.getSenderId() != null) {
            userRepository.findById(src.getSenderId()).ifPresent(entity::setSender);
        }
        entity.setContent(src.getContent());
        entity.setType(MessageType.of(src.getType()));
        entity.setTimestamp(src.getTimestamp());
        entity.setEditedAt(src.getEditedAt());
        entity.setDeletedForEveryone(src.isDeletedForEveryone());
        entity.setMetadata(src.getMetadata());

        return entity;
    }
}
