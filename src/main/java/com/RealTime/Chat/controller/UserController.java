package com.RealTime.Chat.controller;

import com.RealTime.Chat.config.AuthContext;
import com.RealTime.Chat.model.FriendRequest;
import com.RealTime.Chat.model.UserResponse;
import com.RealTime.Chat.service.PresenceService;
import com.RealTime.Chat.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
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
    private final PresenceService presenceService;
    private final AuthContext authContext;

    @GetMapping
    public List<UserResponse> listUsers(HttpServletRequest request) {
        authContext.require(request);
        return userService.listUsers();
    }

    @PostMapping("/presence")
    public ResponseEntity<Void> presence(
            @RequestBody PresenceRequest body,
            HttpServletRequest request) {
        boolean online = body == null || body.online() == null || body.online();
        presenceService.setOnline(authContext.require(request).getId(), online);
        return ResponseEntity.ok().build();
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

    public record PresenceRequest(Boolean online) {
    }
}
