package com.RealTime.Chat.controller;

import com.RealTime.Chat.config.AuthContext;
import com.RealTime.Chat.model.FriendRequest;
import com.RealTime.Chat.model.UserResponse;
import com.RealTime.Chat.service.PresenceService;
import com.RealTime.Chat.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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
        UUID viewerId = authContext.require(request).getId();
        return userService.listUsers(viewerId);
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
            @RequestBody FriendRequest req,
            HttpServletRequest request) {

        UUID authenticatedUserId = authContext.require(request).getId();
        requireSameUser(currentUserId, authenticatedUserId);
        return ResponseEntity.ok(userService.addFriend(authenticatedUserId, req.getPhoneNumber()));
    }

    @GetMapping("/{currentUserId}/friends")
    public ResponseEntity<List<UserResponse>> getFriends(
            @PathVariable UUID currentUserId,
            HttpServletRequest request) {
        UUID authenticatedUserId = authContext.require(request).getId();
        requireSameUser(currentUserId, authenticatedUserId);
        return ResponseEntity.ok(userService.getFriends(authenticatedUserId));
    }

    @GetMapping("/{viewerId}/friend/{targetId}")
    public ResponseEntity<UserResponse> getFriend(
            @PathVariable UUID viewerId,
            @PathVariable UUID targetId,
            HttpServletRequest request) {

        UUID authenticatedUserId = authContext.require(request).getId();
        requireSameUser(viewerId, authenticatedUserId);
        return ResponseEntity.ok(userService.getUser(authenticatedUserId, targetId));
    }

    private void requireSameUser(UUID requestedUserId, UUID authenticatedUserId) {
        if (!authenticatedUserId.equals(requestedUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access another user's data"
            );
        }
    }

    public record PresenceRequest(Boolean online) {
    }
}
