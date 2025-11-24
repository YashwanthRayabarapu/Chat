package com.RealTime.Chat.repository;

import com.RealTime.Chat.entity.UserPrivacySettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPrivacyRepository extends JpaRepository<UserPrivacySettings, Long> {
}
