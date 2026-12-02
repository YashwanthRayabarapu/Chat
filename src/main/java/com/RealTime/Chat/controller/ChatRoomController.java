package com.RealTime.Chat.controller;

import com.RealTime.Chat.config.AuthContext;
import com.RealTime.Chat.dto.LightweightChatRoomDto;
import com.RealTime.Chat.model.ChatMessageResponse;
import com.RealTime.Chat.model.CreateGroupChatRequest;
import com.RealTime.Chat.service.ChatRoomService;
import com.RealTime.Chat.service.MessageService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/ChatRoom")
@RequiredArgsConstructor
public class ChatRoomController {

    private final ChatRoomService chatRoomService;
    private final MessageService messageService;
    private final AuthContext authContext;

    @PostMapping("/create/privateChat")
    public ResponseEntity<LightweightChatRoomDto> createPrivateChatRoom(
            @RequestParam final UUID friendId,
            final HttpServletRequest request) {
        final UUID me = authContext.require(request).getId();
        if (me.equals(friendId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose someone else to chat with");
        }
        return ResponseEntity.ok(chatRoomService.createPrivateChatRoom(me, friendId));
    }

    @PostMapping("/create/group")
    public ResponseEntity<LightweightChatRoomDto> createGroup(
            @RequestBody final CreateGroupChatRequest req,
            final HttpServletRequest request
    ) {
        final UUID authenticatedUserId = authContext.require(request).getId();
        return ResponseEntity.ok(chatRoomService.createGroupChat(req, authenticatedUserId));
    }

    @GetMapping("/{chatRoomId}")
    public LightweightChatRoomDto getChatRoom(
            @PathVariable final UUID chatRoomId,
            final HttpServletRequest request) {
        final UUID me = authContext.require(request).getId();
        return chatRoomService.getChatRoomById(chatRoomId, me);
    }

    @GetMapping("/user/{currentUserId}")
    public List<LightweightChatRoomDto> getAllChatRooms(
            @PathVariable final UUID currentUserId,
            final HttpServletRequest request) {
        final UUID me = authContext.require(request).getId();
        if (!me.equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot view another user's chats");
        }
        return chatRoomService.getAllChatRooms(me);
    }

    @GetMapping("/{chatRoomId}/messages")
    public List<ChatMessageResponse> messages(
            @PathVariable final UUID chatRoomId,
            @RequestParam(defaultValue = "0") final int page,
            @RequestParam(defaultValue = "50") final int size,
            @RequestParam(required = false) final Long afterSeq,
            final HttpServletRequest request) {
        final UUID userId = authContext.require(request).getId();
        if (afterSeq != null) {
            return messageService.historyAfter(chatRoomId, userId, afterSeq, size);
        }
        return messageService.history(chatRoomId, userId, page, size);
    }

    @PostMapping("/{chatRoomId}/messages")
    public ChatMessageResponse send(
            @PathVariable final UUID chatRoomId,
            @RequestBody final SendMessageRequest body,
            final HttpServletRequest request) {
        final String content = body == null ? null : body.content();
        final String uuid = body == null || body.uuid() == null ? UUID.randomUUID().toString() : body.uuid();
        try {
            final UUID userId = authContext.require(request).getId();
            return messageService.sendText(chatRoomId, userId, content, uuid);
        } catch (final MessageService.DuplicateMessageException ex) {
            // A concurrent request with the same uuid already committed the message.
            return messageService.findByUuidResponse(uuid, chatRoomId, authContext.require(request).getId());
        }
    }

    public record SendMessageRequest(String content, String uuid) {
    }
}
