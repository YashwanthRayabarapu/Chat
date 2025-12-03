package com.RealTime.Chat.controller;

import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.model.CreateUserRequest;
import com.RealTime.Chat.model.FriendRequest;
import com.RealTime.Chat.model.UserResponse;
import com.RealTime.Chat.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/create")
    public ResponseEntity<UserResponse> create(@RequestBody CreateUserRequest req) {
        return ResponseEntity.ok(userService.createUser(req));
    }

    @PostMapping("/{currentUserId}/friends")
    public ResponseEntity<UserResponse> addFriend(
            @PathVariable UUID currentUserId,
            @RequestBody FriendRequest req) {

        return ResponseEntity.ok(userService.addFriend(currentUserId, req.getPhoneNumber()));
    }

    @GetMapping("/{currentUserId}/friends")
    public ResponseEntity<List<UserResponse>> getFriends(@PathVariable UUID currentUserId) {
        return ResponseEntity.ok(userService.getFriends(currentUserId));
    }

    @GetMapping("/{viewerId}/friend/{targetId}")
    public ResponseEntity<UserResponse> getFriend(
            @PathVariable UUID viewerId,
            @PathVariable UUID targetId) {

        return ResponseEntity.ok(userService.getUser(viewerId, targetId));
    }
}
