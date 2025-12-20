package com.RealTime.Chat.model;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponse {
    private AuthUserDto user;
    private String token;
}


