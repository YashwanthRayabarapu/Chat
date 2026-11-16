package com.RealTime.Chat.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Entity
@Table(name = "user_privacy_settings")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPrivacySettings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String avatarVisibility;   // everyone, contacts, nobody
    private String lastSeenVisibility;
    private String statusVisibility;
    private String onlineVisibility;
    private boolean readReceiptsEnabled;

    @ElementCollection
    @CollectionTable(
            name = "blocked_users",
            joinColumns = @JoinColumn(name = "privacy_settings_id")
    )
    @Column(name = "blocked_user_id")
    private List<UUID> blockedUsers;

}
