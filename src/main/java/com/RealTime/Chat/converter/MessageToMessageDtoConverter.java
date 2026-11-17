package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.MessageDTO;
import com.RealTime.Chat.entity.Message;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageToMessageDtoConverter implements Converter<Message, MessageDTO> {

    @Override
    public MessageDTO convert(final MappingContext<Message, MessageDTO> context) {
        final Message src = context.getSource();
        if (src == null) return null;

        final MessageDTO dto = context.getDestination() != null ? context.getDestination()
                : new MessageDTO();

        dto.setId(src.getId());
        dto.setChatRoomId(src.getChatRoom() != null ? src.getChatRoom().getId() : null);
        dto.setSenderId(src.getSender() != null ? src.getSender().getId() : null);
        dto.setContent(src.getContent());
        dto.setType(src.getType().getValue());
        dto.setTimestamp(src.getTimestamp());
        dto.setEditedAt(src.getEditedAt());
        dto.setDeletedForEveryone(src.isDeletedForEveryone());
        dto.setMetadata(src.getMetadata());

        return dto;
    }
}
