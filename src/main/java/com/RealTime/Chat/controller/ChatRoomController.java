package com.RealTime.Chat.controller;

import com.RealTime.Chat.dto.LightweightChatRoomDto;
import com.RealTime.Chat.model.CreateGroupChatRequest;
import com.RealTime.Chat.service.ChatRoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/ChatRoom")
@RequiredArgsConstructor
public class ChatRoomController {

    private final ChatRoomService chatRoomService;

    @PostMapping("/create/privateChat")
    public ResponseEntity<LightweightChatRoomDto> createPrivateChatRoom(
            @RequestParam UUID currentUserId,
            @RequestParam UUID friendId) {
        return ResponseEntity.ok(chatRoomService.createPrivateChatRoom(currentUserId, friendId));
    }

    @PostMapping("/create/group")
    public ResponseEntity<LightweightChatRoomDto> createGroup(
            @RequestBody CreateGroupChatRequest req
    ) {
        return ResponseEntity.ok(chatRoomService.createGroupChat(req));
    }

    @GetMapping("/{chatRoomId}")
    public LightweightChatRoomDto getChatRoom(
            @PathVariable UUID chatRoomId,
            @RequestParam UUID currentUserId) {
        return chatRoomService.getChatRoomById(chatRoomId, currentUserId);
    }

    @GetMapping("/user/{currentUserId}")
    public List<LightweightChatRoomDto> getAllChatRooms(@PathVariable UUID currentUserId) {
        return chatRoomService.getAllChatRooms(currentUserId);
    }

}
