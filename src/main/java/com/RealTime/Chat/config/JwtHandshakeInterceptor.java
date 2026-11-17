package com.RealTime.Chat.config;

import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * Copies the HTTP authentication token into the server-side WebSocket session.
 * The token is validated again on STOMP CONNECT by JwtStompChannelInterceptor.
 */
@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    static final String AUTH_TOKEN_ATTRIBUTE = "CHAT_AUTH_TOKEN";

    @Value("${app.auth.cookie-name:chat_token}")
    private String cookieName;

    @Override
    public boolean beforeHandshake(
            final ServerHttpRequest request,
            final ServerHttpResponse response,
            final WebSocketHandler wsHandler,
            final Map<String, Object> attributes) {

        String token = bearerToken(request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION));
        if (token == null && request instanceof final ServletServerHttpRequest servletRequest) {
            final Cookie[] cookies = servletRequest.getServletRequest().getCookies();
            if (cookies != null) {
                for (final Cookie cookie : cookies) {
                    if (cookieName.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                        token = cookie.getValue();
                        break;
                    }
                }
            }
        }

        if (token != null) {
            attributes.put(AUTH_TOKEN_ATTRIBUTE, token);
        }
        // Authentication is enforced on STOMP CONNECT. This also permits clients
        // that send a bearer token in the STOMP CONNECT native headers.
        return true;
    }

    @Override
    public void afterHandshake(
            final ServerHttpRequest request,
            final ServerHttpResponse response,
            final WebSocketHandler wsHandler,
            final Exception exception) {
        // No post-handshake work required.
    }

    private String bearerToken(final String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        final String token = authorization.substring(7).trim();
        return token.isEmpty() ? null : token;
    }
}
