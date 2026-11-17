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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

import static java.lang.Boolean.FALSE;

@Service
@RequiredArgsConstructor
public class ChatRoomService {

    private final ChatRoomRepository chatRoomRepository;
    private final UserRepository userRepository;
    private final ChatRoomUserRepository chatRoomUserRepository;

    @Transactional
    public LightweightChatRoomDto createPrivateChatRoom(final UUID currentUserId, final UUID friendId) {


        final Optional<ChatRoom> chatExists = checkIfRoomAlreadyExists(currentUserId, friendId);
        if (chatExists.isPresent()) {
            return mapToChatResponse(chatExists.get(), currentUserId);
        }
        final var currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new RuntimeException("User not Found"));
        final var userFriend = userRepository.findById(friendId)
                .orElseThrow(() -> new RuntimeException("User not Found"));

        final ChatRoom chatRoom = ChatRoom.builder()
                .groupChat(FALSE)
                .createdBy(currentUser)
                .createdAt(LocalDateTime.now())
                .build();

        chatRoomRepository.save(chatRoom);

        final ChatRoomUser cru1 = ChatRoomUser.builder()
                .chatRoom(chatRoom)
                .user(currentUser)
                .joinedAt(LocalDateTime.now())
                .build();

        final ChatRoomUser cru2 = ChatRoomUser.builder()
                .chatRoom(chatRoom)
                .user(userFriend)
                .joinedAt(LocalDateTime.now())
                .build();

        chatRoomUserRepository.save(cru1);
        chatRoomUserRepository.save(cru2);

        chatRoom.setParticipants(Arrays.asList(cru1, cru2));
        return mapToChatResponse(chatRoom, currentUserId);
    }

    @Transactional
    public LightweightChatRoomDto createGroupChat(
            final CreateGroupChatRequest req,
            final UUID authenticatedUserId) {

        final User creator = userRepository.findById(authenticatedUserId)
                .orElseThrow(() -> new RuntimeException("User Not Found"));

        final ChatRoom chatRoom = ChatRoom.builder()
                .name(req.getName())
                .groupChat(true)
                .createdBy(creator)
                .createdAt(LocalDateTime.now())
                .build();

        chatRoomRepository.save(chatRoom);

        final Set<UUID> memberIds = new LinkedHashSet<>();
        memberIds.add(authenticatedUserId);
        if (req.getMembers() != null) {
            memberIds.addAll(req.getMembers());
        }

        for (final UUID userId : memberIds) {
            final User member = userId.equals(authenticatedUserId)
                    ? creator
                    : userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User Not Found"));

            chatRoomUserRepository.save(ChatRoomUser.builder()
                    .chatRoom(chatRoom)
                    .user(member)
                    .isAdmin(userId.equals(authenticatedUserId))
                    .joinedAt(LocalDateTime.now())
                    .build());
        }

        return mapToChatResponse(chatRoom, authenticatedUserId);
    }

    private Optional<ChatRoom> checkIfRoomAlreadyExists(final UUID currentUserId, final UUID friendId) {
        return chatRoomRepository.checkIfRoomAlreadyExists(currentUserId, friendId);
    }

    @Transactional
    public LightweightChatRoomDto getChatRoomById(final UUID chatRoomId, final UUID currentUserId) {
        final ChatRoom chatRoom = chatRoomRepository.findById(chatRoomId)
                .orElseThrow(() -> new RuntimeException("ChatRoom not Found"));
        return mapToChatResponse(chatRoom, currentUserId);
    }

    public List<LightweightChatRoomDto> getAllChatRooms(final UUID currentUserId) {
        final Map<UUID, ChatRoom> unique = new LinkedHashMap<>();
        for (final ChatRoom room : chatRoomRepository.findAllForUser(currentUserId)) {
            unique.putIfAbsent(room.getId(), room);
        }

        final List<ChatRoom> ordered = new ArrayList<>(unique.values());
        ordered.sort(this::compareByLatestMessage);

        return ordered.stream()
                .map(room -> mapToChatResponse(room, currentUserId))
                .toList();
    }

    private int compareByLatestMessage(final ChatRoom left, final ChatRoom right) {
        final LocalDateTime leftTime = left.getLastMessage() != null ? left.getLastMessage().getTimestamp() : null;
        final LocalDateTime rightTime = right.getLastMessage() != null ? right.getLastMessage().getTimestamp() : null;
        if (leftTime == null && rightTime == null) {
            final LocalDateTime leftCreated = left.getCreatedAt();
            final LocalDateTime rightCreated = right.getCreatedAt();
            if (leftCreated == null || rightCreated == null) {
                return 0;
            }
            return rightCreated.compareTo(leftCreated);
        }
        if (leftTime == null) {
            return 1;
        }
        if (rightTime == null) {
            return -1;
        }
        return rightTime.compareTo(leftTime);
    }

    private LightweightChatRoomDto mapToChatResponse(final ChatRoom chatRoom, final UUID currentUserId) {
        final List<ChatParticipant> participants = chatRoom.getParticipants() == null
                ? List.of()
                : chatRoom.getParticipants().stream()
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


    private String resolvePrivateChatName(final UUID chatRoomId, final UUID currentUserId, final Map<UUID, List<ChatParticipant>> participantsMap) {
        return participantsMap.getOrDefault(chatRoomId, Collections.emptyList())
                .stream()
                .filter(p -> !p.getId().equals(currentUserId))
                .map(ChatParticipant::getDisplayName)
                .findFirst()
                .orElse("Unknown");
    }
}
