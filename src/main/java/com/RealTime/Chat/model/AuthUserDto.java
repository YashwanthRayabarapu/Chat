package com.RealTime.Chat.model;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@Builder
public class AuthUserDto {
    private UUID id;
    private String username;
    private String displayName;
    private String email;
    private String avatarUrl;
    private boolean online;
    private List<String> roles;
}


