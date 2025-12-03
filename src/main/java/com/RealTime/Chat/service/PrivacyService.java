package com.RealTime.Chat.service;

import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.repository.ChatRoomUserRepository;
import com.RealTime.Chat.repository.FriendRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PrivacyService {

    private final FriendRepository friendRepository;

    public boolean isContact(User viewer, User target) {
        if (viewer.getId().equals(target.getId())) {
            return true;
        }
        return friendRepository.existsByUserAndFriend(viewer, target);
    }

    public boolean canShow(String rule, boolean isContact) {
        if (rule == null) return true;
        return switch (rule) {
            case "everyone" -> true;
            case "contacts" -> isContact;
            case "nobody" -> false;
            default -> false;
        };
    }
}
