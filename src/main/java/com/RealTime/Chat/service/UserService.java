package com.RealTime.Chat.service;

import com.RealTime.Chat.entity.Friend;
import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.entity.UserPrivacySettings;
import com.RealTime.Chat.model.CreateUserRequest;
import com.RealTime.Chat.model.UserResponse;
import com.RealTime.Chat.repository.FriendRepository;
import com.RealTime.Chat.repository.UserPrivacyRepository;
import com.RealTime.Chat.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserPrivacyRepository userPrivacyRepository;
    private final PrivacyService privacyService;
    private final FriendRepository friendRepository;
    private final ChatRoomService chatRoomService;

    public User getUserById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest req) {
        if (userRepository.existsByPhoneNumber(req.getPhoneNumber()))
            throw new RuntimeException("Phone number already exists");

        User user = User.builder()
                .phoneNumber(req.getPhoneNumber())
                .username(req.getUsername())
                .displayName(req.getDisplayName())
                .createdAt(LocalDateTime.now())
                .online(false)
                .build();

        UserPrivacySettings privacy = UserPrivacySettings.builder()
                .user(user)
                .avatarVisibility("contacts")
                .lastSeenVisibility("contacts")
                .statusVisibility("contacts")
                .onlineVisibility("everyone")
                .build();

        user.setPrivacySettings(privacy);
        userRepository.save(user);
        return mapToUserResponse(user, user);
    }

    @Transactional
    public UserResponse addFriend(UUID currentUserId, String friendPhoneNumber) {
        User currentUser = getUserById(currentUserId);
        User friend = userRepository.findByPhoneNumber(friendPhoneNumber)
                .orElseThrow(() -> new RuntimeException("User with phone number not found"));

        if (currentUser.getId().equals(friend.getId()))
            throw new RuntimeException("Cannot add yourself as friend");

        if (friendRepository.existsByUserAndFriend(currentUser, friend))
            throw new RuntimeException("User is already your friend");

        Friend newFriend = Friend.builder()
                .user(currentUser)
                .friend(friend)
                .createdAt(LocalDateTime.now())
                .build();
        friendRepository.save(newFriend);

        chatRoomService.createPrivateChatRoom(currentUserId, friend.getId());

        return mapToUserResponse(currentUser, friend);
    }

    public List<UserResponse> getFriends(UUID currentUserId) {
        User currentUser = getUserById(currentUserId);
        List<Friend> friends = friendRepository.findByUser(currentUser);

        return friends.stream()
                .map(f -> mapToUserResponse(currentUser, f.getFriend()))
                .toList();
    }

    public UserResponse getUser(UUID viewerId, UUID targetId) {
        User viewer = getUserById(viewerId);
        User target = getUserById(targetId);

        boolean isContact = privacyService.isContact(viewer, target);
        if (!isContact) {
            throw new RuntimeException("User is not your friend");
        }

        return mapToUserResponse(viewer, target);
    }

    public UserResponse mapToUserResponse(User viewer, User target) {
        boolean isContact = privacyService.isContact(viewer, target);
        UserPrivacySettings p = target.getPrivacySettings();

        return UserResponse.builder()
                .id(target.getId())
                .displayName(privacyService.canShow(p.getStatusVisibility(), isContact)
                        ? target.getDisplayName() : null)
                .avatarUrl(privacyService.canShow(p.getAvatarVisibility(), isContact)
                        ? target.getAvatarUrl() : null)
                .statusMessage(privacyService.canShow(p.getStatusVisibility(), isContact)
                        ? target.getStatusMessage() : null)
                .lastSeenAt(privacyService.canShow(p.getLastSeenVisibility(), isContact)
                        ? target.getLastSeenAt() : null)
                .online(privacyService.canShow(p.getOnlineVisibility(), isContact)
                        ? target.isOnline() : null)
                .build();
    }
}
