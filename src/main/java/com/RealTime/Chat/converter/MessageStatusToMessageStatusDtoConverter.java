package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.MessageStatusDTO;
import com.RealTime.Chat.entity.MessageStatus;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageStatusToMessageStatusDtoConverter implements Converter<MessageStatus, MessageStatusDTO> {

    @Override
    public MessageStatusDTO convert(final MappingContext<MessageStatus, MessageStatusDTO> context) {
        final MessageStatus src = context.getSource();
        if (src == null) return null;

        final MessageStatusDTO dto = context.getDestination() != null ? context.getDestination()
                : new MessageStatusDTO();

        dto.setId(src.getId());
        dto.setMessageId(src.getMessage() != null ? src.getMessage().getId() : null);
        dto.setUserId(src.getUser() != null ? src.getUser().getId() : null);
        dto.setMessageDeliveryStatus(src.getDeliveredAt());
        dto.setReadAt(src.getReadAt());

        return dto;
    }
}
