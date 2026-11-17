package com.RealTime.Chat.service;

import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.repository.FriendRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PrivacyService {

    private final FriendRepository friendRepository;

    public boolean isContact(final User viewer, final User target) {
        return viewer.getId().equals(target.getId()) || friendRepository.existsByUserAndFriend(viewer, target);
    }

    public boolean canShow(final String rule, final boolean isContact) {
        if (rule == null) return true;
        return switch (rule) {
            case "everyone" -> true;
            case "contacts" -> isContact;
            case "nobody" -> false;
            default -> false;
        };
    }
}
