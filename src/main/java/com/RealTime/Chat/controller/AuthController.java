package com.RealTime.Chat.controller;

import com.RealTime.Chat.model.CreateUserRequest;
import com.RealTime.Chat.model.LoginRequest;
import com.RealTime.Chat.model.LoginResponse;
import com.RealTime.Chat.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(
            @RequestBody RegisterRequestBody body
    ) {
        CreateUserRequest userReq = new CreateUserRequest();
        userReq.setPhoneNumber(body.phoneNumber());
        userReq.setUsername(body.username());
        userReq.setDisplayName(body.displayName());

        LoginResponse resp = authService.register(userReq, body.password());
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    public record RegisterRequestBody(
            String phoneNumber,
            String username,
            String displayName,
            String password
    ) {
    }
}


