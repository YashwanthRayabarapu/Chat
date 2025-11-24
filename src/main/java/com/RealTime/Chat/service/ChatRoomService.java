package com.RealTime.Chat.service;

import com.RealTime.Chat.dto.ChatParticipant;
import com.RealTime.Chat.dto.LightweightChatRoomDto;
import com.RealTime.Chat.entity.ChatRoom;
import com.RealTime.Chat.entity.ChatRoomUser;
import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.model.CreateGroupChatRequest;
import com.RealTime.Chat.repository.ChatRoomRepository;
import com.RealTime.Chat.repository.ChatRoomUserRepository;
import com.RealTime.Chat.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static java.lang.Boolean.FALSE;

@Service
public class ChatRoomService {

    private ChatRoomRepository chatRoomRepository;
    private UserRepository userRepository;
    private ChatRoomUserRepository chatRoomUserRepository;

    @Transactional
    public LightweightChatRoomDto createPrivateChatRoom(Long currentUserId, Long friendId) {


        Optional<ChatRoom> chatExists = checkIfRoomAlreadyExists(currentUserId, friendId);
        if (chatExists.isPresent()) {
            return mapToChatResponse(chatExists.get(), currentUserId);
        }
        var currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new RuntimeException("User not Found"));
        var userFriend = userRepository.findById(friendId)
                .orElseThrow(() -> new RuntimeException("User not Found"));

        ChatRoom chatRoom = ChatRoom.builder()
                .groupChat(FALSE)
                .createdBy(currentUser)
                .build();

        chatRoomRepository.save(chatRoom);

        chatRoomUserRepository.save(
                ChatRoomUser.builder()
                        .chatRoom(chatRoom)
                        .user(currentUser)
                        .build());

        chatRoomUserRepository.save(
                ChatRoomUser.builder()
                        .chatRoom(chatRoom)
                        .user(userFriend)
                        .build());
        return mapToChatResponse(chatRoom, currentUserId);
    }

    public LightweightChatRoomDto createGroupChat(CreateGroupChatRequest req) {

        User creator = userRepository.findById(req.getCreatorId())
                .orElseThrow(() -> new RuntimeException("User Not Found"));

        ChatRoom chatRoom = ChatRoom.builder()
                .name(req.getName())
                .groupChat(true)
                .createdBy(creator)
                .createdAt(LocalDateTime.now())
                .build();

        chatRoomRepository.save(chatRoom);

        for (Long userId : req.getMembers()) {
            User u = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User Not Found"));

            chatRoomUserRepository.save(ChatRoomUser.builder()
                    .chatRoom(chatRoom)
                    .user(u)
                    .isAdmin(userId.equals(req.getCreatorId()))
                    .joinedAt(LocalDateTime.now())
                    .build());
        }

        return mapToChatResponse(chatRoom, req.getCreatorId());
    }

    private Optional<ChatRoom> checkIfRoomAlreadyExists(Long currentUserId, Long friendId) {
        return chatRoomRepository.checkIfRoomAlreadyExists(currentUserId, friendId);
    }

    public LightweightChatRoomDto getChatRoomById(Long chatRoomId, Long currentUserId) {
        ChatRoom chatRoom = chatRoomRepository.findById(chatRoomId)
                .orElseThrow(() -> new RuntimeException("ChatRoom not Found"));
        return mapToChatResponse(chatRoom, currentUserId);
    }

    public List<LightweightChatRoomDto> getAllChatRooms(Long currentUserId) {

        List<LightweightChatRoomDto> rooms = chatRoomRepository.findChatRoomsByUserId(currentUserId);

        if (rooms.isEmpty()) return rooms;

        List<Long> chatRoomIds = rooms.stream()
                .map(LightweightChatRoomDto::getChatRoomId)
                .toList();

        Map<Long, List<ChatParticipant>> participantsMap = chatRoomUserRepository
                .findByChatRoomIds(chatRoomIds)
                .stream()
                .collect(Collectors.groupingBy(
                        cru -> cru.getChatRoom().getId(),
                        Collectors.mapping(
                                cru -> ChatParticipant.fromEntity(cru.getUser()),
                                Collectors.toList())
                ));

        // Step 3: Assign participants & fix private chat names
        rooms.forEach(dto -> {
            dto.setParticipants(
                    participantsMap.getOrDefault(dto.getChatRoomId(), Collections.emptyList())
            );

            if (!dto.isGroupChat() && (dto.getName() == null || dto.getName().isEmpty())) {
                dto.setName(resolvePrivateChatName(dto.getChatRoomId(), currentUserId, participantsMap));
            }
        });

        return rooms;
    }

    private LightweightChatRoomDto mapToChatResponse(ChatRoom chatRoom, Long currentUserId) {
        List<ChatParticipant> participants = chatRoom.getParticipants()
                .stream()
                .map(cru -> ChatParticipant.fromEntity(cru.getUser()))
                .toList();

        String name = chatRoom.getName();
        if (!chatRoom.isGroupChat() && (name == null || name.isEmpty())) {
            name = participants.stream()
                    .filter(p -> !p.getId().equals(currentUserId))
                    .map(ChatParticipant::getDisplayName)
                    .findFirst()
                    .orElse("Unknown");
        }

        return LightweightChatRoomDto.builder()
                .chatRoomId(chatRoom.getId())
                .isGroupChat(chatRoom.isGroupChat())
                .name(name)
                .createdAt(chatRoom.getCreatedAt())
                .lastMessageId(chatRoom.getLastMessage() != null ? chatRoom.getLastMessage().getId() : null)
                .lastMessageContent(chatRoom.getLastMessage() != null ? chatRoom.getLastMessage().getContent() : null)
                .lastMessageTime(chatRoom.getLastMessage() != null ? chatRoom.getLastMessage().getTimestamp() : null)
                .participants(participants)
                .build();
    }


    private String resolvePrivateChatName(Long chatRoomId, Long currentUserId, Map<Long, List<ChatParticipant>> participantsMap) {
        return participantsMap.getOrDefault(chatRoomId, Collections.emptyList())
                .stream()
                .filter(p -> !p.getId().equals(currentUserId))
                .map(ChatParticipant::getDisplayName)
                .findFirst()
                .orElse("Unknown");
    }
}
