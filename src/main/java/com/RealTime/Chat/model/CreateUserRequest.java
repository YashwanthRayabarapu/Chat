package com.RealTime.Chat.model;

import lombok.Data;

@Data
public class CreateUserRequest {
    private String phoneNumber;
    private String username;
    private String displayName;
    private String email;
    private String avatarUrl;
}
