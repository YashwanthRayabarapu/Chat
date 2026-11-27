package com.RealTime.Chat.config;

import com.RealTime.Chat.model.AuthUserDto;
import com.RealTime.Chat.repository.ChatRoomUserRepository;
import com.RealTime.Chat.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Authenticates STOMP sessions and authorizes client SEND/SUBSCRIBE frames.
 */
@Component
public class JwtStompChannelInterceptor implements ChannelInterceptor {

    static final String AUTHENTICATED_USER_ID_ATTRIBUTE = "CHAT_AUTHENTICATED_USER_ID";
    private static final Pattern ROOM_TOPIC =
            Pattern.compile("^/topic/chatroom\\.([0-9a-fA-F-]{36})$");

    private final AuthService authService;
    private final ChatRoomUserRepository chatRoomUserRepository;

    public JwtStompChannelInterceptor(
            @Lazy final AuthService authService,
            final ChatRoomUserRepository chatRoomUserRepository) {
        this.authService = authService;
        this.chatRoomUserRepository = chatRoomUserRepository;
    }

    @Override
    public Message<?> preSend(final Message<?> message, final MessageChannel channel) {
        final StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnect(message, accessor);
            return message;
        }

        final Principal principal = accessor.getUser();
        if (principal == null) {
            throw new MessageDeliveryException(message, "Unauthenticated STOMP session");
        }

        if (StompCommand.SEND.equals(accessor.getCommand())) {
            if (!"/app/chat.send".equals(accessor.getDestination())) {
                throw new MessageDeliveryException(message, "STOMP destination is not allowed");
            }
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscription(message, accessor, principal);
        }

        return message;
    }

    private void authenticateConnect(final Message<?> message, final StompHeaderAccessor accessor) {
        final Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        String token = null;

        if (sessionAttributes != null) {
            final Object sessionToken = sessionAttributes.get(JwtHandshakeInterceptor.AUTH_TOKEN_ATTRIBUTE);
            if (sessionToken instanceof final String value) {
                token = value;
            }
        }

        if (token == null) {
            token = bearerToken(accessor.getFirstNativeHeader("Authorization"));
        }

        final AuthUserDto user = token == null ? null : authService.validateToken(token);
        if (user == null || user.getId() == null) {
            throw new MessageDeliveryException(message, "A valid JWT is required to connect");
        }

        final String userId = user.getId().toString();
        if (sessionAttributes != null) {
            sessionAttributes.remove(JwtHandshakeInterceptor.AUTH_TOKEN_ATTRIBUTE);
            sessionAttributes.put(AUTHENTICATED_USER_ID_ATTRIBUTE, userId);
        }

        accessor.setUser(new UsernamePasswordAuthenticationToken(
                userId,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        ));
    }

    private void authorizeSubscription(
            final Message<?> message,
            final StompHeaderAccessor accessor,
            final Principal principal) {

        final String destination = accessor.getDestination();
        if (destination == null) {
            throw new MessageDeliveryException(message, "A subscription destination is required");
        }

        // Spring resolves this to the current user's private queue.
        if (destination.startsWith("/user/queue/")) {
            return;
        }

        final Matcher matcher = ROOM_TOPIC.matcher(destination);
        if (!matcher.matches()) {
            // In particular, do not permit global /topic/presence subscriptions.
            throw new MessageDeliveryException(message, "Subscription destination is not allowed");
        }

        final UUID roomId;
        final UUID userId;
        try {
            roomId = UUID.fromString(matcher.group(1));
            userId = UUID.fromString(principal.getName());
        } catch (final IllegalArgumentException ex) {
            throw new MessageDeliveryException(message, "Invalid room or authenticated user identifier");
        }

        if (!chatRoomUserRepository.existsByUser_IdAndChatRoom_Id(userId, roomId)) {
            throw new MessageDeliveryException(message, "You are not a member of this conversation");
        }
    }

    private String bearerToken(final String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        final String token = authorization.substring(7).trim();
        return token.isEmpty() ? null : token;
    }
}
