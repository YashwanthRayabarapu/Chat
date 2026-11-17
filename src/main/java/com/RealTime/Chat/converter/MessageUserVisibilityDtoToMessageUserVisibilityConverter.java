package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.MessageUserVisibilityDTO;
import com.RealTime.Chat.entity.MessageUserVisibility;
import com.RealTime.Chat.repository.MessageRepository;
import com.RealTime.Chat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageUserVisibilityDtoToMessageUserVisibilityConverter
        implements Converter<MessageUserVisibilityDTO, MessageUserVisibility> {

    private final UserRepository userRepository;
    private final MessageRepository messageRepository;

    @Override
    public MessageUserVisibility convert(final MappingContext<MessageUserVisibilityDTO, MessageUserVisibility> context) {
        final MessageUserVisibilityDTO src = context.getSource();
        if (src == null) return null;

        final var entity = context.getDestination() != null ? context.getDestination()
                : new MessageUserVisibility();
        entity.setId(src.getId());
        if (src.getUserId() != null) {
            userRepository.findById(src.getUserId()).ifPresent(entity::setUser);
        }

        if (src.getMessageId() != null) {
            messageRepository.findById(src.getMessageId()).ifPresent(entity::setMessage);
        }
        entity.setDeletedAt(src.getDeletedAt());

        return entity;
    }
}
