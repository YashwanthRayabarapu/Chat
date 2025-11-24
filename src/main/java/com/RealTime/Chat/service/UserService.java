package com.RealTime.Chat.service;

import com.RealTime.Chat.dto.UserDTO;
import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.entity.UserPrivacySettings;
import com.RealTime.Chat.model.CreateUserRequest;
import com.RealTime.Chat.model.UserResponse;
import com.RealTime.Chat.repository.UserPrivacyRepository;
import com.RealTime.Chat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final UserPrivacyRepository userPrivacyRepository;
    private final PrivacyService privacyService;
    private final ModelMapper modelMapper;

    public UserDTO getUserById(Long userId) {
        var user = userRepository.findById(userId);
        return modelMapper.map(user, UserDTO.class);
    }

    public User createUser(CreateUserRequest req) {

        if (userRepository.existsByPhoneNumber(req.getPhoneNumber()))
            throw new RuntimeException("Phone number already exists");

        User user = User.builder()
                .phoneNumber(req.getPhoneNumber())
                .username(req.getUsername())
                .displayName(req.getDisplayName())
                .createdAt(LocalDateTime.now())
                .online(false)
                .build();

        userRepository.save(user);

        UserPrivacySettings privacy = UserPrivacySettings.builder()
                .user(user)
                .avatarVisibility("contacts")
                .lastSeenVisibility("contacts")
                .statusVisibility("contacts")
                .onlineVisibility("everyone")
                .build();

        userPrivacyRepository.save(privacy);

        return user;
    }

    public UserResponse getUser(Long viewerId, Long targetId) {

        User viewer = userRepository.findById(viewerId).orElseThrow();
        User target = userRepository.findById(targetId).orElseThrow();

        boolean isContact = privacyService.isContact(viewer, target);
        UserPrivacySettings p = target.getPrivacySettings();

        return UserResponse.builder()
                .id(target.getId())
                .displayName(
                        privacyService.canShow(p.getStatusVisibility(), isContact)
                                ? target.getDisplayName() : null
                )
                .avatarUrl(
                        privacyService.canShow(p.getAvatarVisibility(), isContact)
                                ? target.getAvatarUrl() : null
                )
                .statusMessage(
                        privacyService.canShow(p.getStatusVisibility(), isContact)
                                ? target.getStatusMessage() : null
                )
                .lastSeenAt(
                        privacyService.canShow(p.getLastSeenVisibility(), isContact)
                                ? target.getLastSeenAt() : null
                )
                .online(
                        privacyService.canShow(p.getOnlineVisibility(), isContact)
                                ? target.isOnline() : null
                )
                .build();
    }
}
