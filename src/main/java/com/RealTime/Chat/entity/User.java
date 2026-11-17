package com.RealTime.Chat.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(unique = true)
    private String email;

    @Column(unique = true)
    private String phoneNumber;

    /**
     * Hashed password (BCrypt). Never expose this in APIs.
     */
    @Column(name = "password_hash")
    private String passwordHash;

    private String displayName;

    @Column(columnDefinition = "TEXT")
    private String avatarUrl;

    private String statusMessage;

    private LocalDateTime lastSeenAt;

    private LocalDateTime createdAt;

    private boolean online;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private UserPrivacySettings privacySettings;
}
