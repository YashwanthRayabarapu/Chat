package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.UserDTO;
import com.RealTime.Chat.entity.User;
import lombok.RequiredArgsConstructor;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserDtoToUserConverter implements Converter<UserDTO, User> {

    @Override
    public User convert(MappingContext<UserDTO, User> context) {
        UserDTO source = context.getSource();
        if (source == null) return null;

        var entity = context.getDestination() != null ? context.getDestination()
                : new User();

        entity.setId(source.getId());
        entity.setUsername(source.getUsername());
        entity.setDisplayName(source.getDisplayName());
        entity.setAvatarUrl(source.getAvatarUrl());
        entity.setStatusMessage(source.getStatusMessage());
        entity.setLastSeenAt(source.getLastSeenAt());
        entity.setCreatedAt(source.getCreatedAt());
        return entity;
    }
}
