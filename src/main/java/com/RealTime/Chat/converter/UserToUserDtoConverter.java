package com.RealTime.Chat.converter;

import com.RealTime.Chat.dto.UserDTO;
import com.RealTime.Chat.entity.User;
import org.modelmapper.Converter;
import org.modelmapper.spi.MappingContext;
import org.springframework.stereotype.Component;


@Component
public class UserToUserDtoConverter implements Converter<User, UserDTO> {

    @Override
    public UserDTO convert(MappingContext<User, UserDTO> context) {
        User src = context.getSource();
        if (src == null) return null;

        UserDTO dto = context.getDestination() != null ? context.getDestination()
                : new UserDTO();

        dto.setId(src.getId());
        dto.setUsername(src.getUsername());
        dto.setPhoneNumber(src.getPhoneNumber());
        dto.setDisplayName(src.getDisplayName());
        dto.setAvatarUrl(src.getAvatarUrl());
        dto.setStatusMessage(src.getStatusMessage());
        dto.setLastSeenAt(src.getLastSeenAt());
        dto.setCreatedAt(src.getCreatedAt());

        return dto;
    }
}
