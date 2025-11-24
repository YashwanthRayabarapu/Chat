package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.MessageUserVisibilityDTO;
import com.RealTime.Chat.entity.MessageUserVisibility;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageUserVisibilityToMessageUserVisibilityDtoConverter
        implements Converter<MessageUserVisibility, MessageUserVisibilityDTO> {

    @Override
    public MessageUserVisibilityDTO convert(MappingContext<MessageUserVisibility, MessageUserVisibilityDTO> context) {
        MessageUserVisibility src = context.getSource();
        if (src == null) return null;

        MessageUserVisibilityDTO dto = context.getDestination() != null ? context.getDestination()
                : new MessageUserVisibilityDTO();

        dto.setId(src.getId());
        dto.setMessageId(src.getMessage() != null ? src.getMessage().getId() : null);
        dto.setUserId(src.getUser() != null ? src.getUser().getId() : null);
        dto.setDeletedAt(src.getDeletedAt());

        return dto;
    }
}
