package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.MessageStatusDTO;
import com.RealTime.Chat.entity.MessageStatus;
import com.RealTime.Chat.repository.MessageRepository;
import com.RealTime.Chat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageStatusDtoToMessageStatusConverter implements Converter<MessageStatusDTO, MessageStatus> {

    private final UserRepository userRepository;
    private final MessageRepository messageRepository;

    @Override
    public MessageStatus convert(final MappingContext<MessageStatusDTO, MessageStatus> context) {
        final MessageStatusDTO src = context.getSource();
        if (src == null) return null;

        final var entity = context.getDestination() != null ? context.getDestination()
                : new MessageStatus();
        entity.setId(src.getId());
        if (src.getMessageId() != null) {
            messageRepository.findById(src.getMessageId()).ifPresent(entity::setMessage);
        }
        if (src.getUserId() != null) {
            userRepository.findById(src.getUserId()).ifPresent(entity::setUser);
        }
        entity.setDeliveredAt(src.getMessageDeliveryStatus());
        entity.setReadAt(src.getReadAt());

        return entity;
    }
}
