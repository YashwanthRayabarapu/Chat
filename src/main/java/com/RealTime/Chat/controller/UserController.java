package com.RealTime.Chat.controller;

import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.model.CreateUserRequest;
import com.RealTime.Chat.model.UserResponse;
import com.RealTime.Chat.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<UserResponse> create(@RequestBody CreateUserRequest req) {
        User u = userService.createUser(req);
        return ResponseEntity.ok(userService.getUser(u.getId(), u.getId()));
    }

    @GetMapping("/{viewerId}/view/{targetId}")
    public ResponseEntity<UserResponse> view(
            @PathVariable Long viewerId,
            @PathVariable Long targetId
    ) {
        return ResponseEntity.ok(userService.getUser(viewerId, targetId));
    }
}
