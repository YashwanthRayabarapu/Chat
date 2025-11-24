package com.RealTime.Chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDTO {
    private Long id;
    private String phoneNumber;
    private String username;
    private String displayName;
    private String avatarUrl;
    private String statusMessage;
    private LocalDateTime lastSeenAt;
    private LocalDateTime createdAt;
}
