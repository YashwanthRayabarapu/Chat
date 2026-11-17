package com.RealTime.Chat.config;

import com.RealTime.Chat.model.AuthUserDto;
import com.RealTime.Chat.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class AuthContext {

    private final AuthService authService;

    @Value("${app.auth.cookie-name:chat_token}")
    private String cookieName;

    public AuthUserDto require(final HttpServletRequest request) {
        final String token = tokenFrom(request);
        final AuthUserDto user = token == null ? null : authService.validateToken(token);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in again.");
        }
        return user;
    }

    public String tokenFrom(final HttpServletRequest request) {
        final String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        if (request.getCookies() == null) {
            return null;
        }
        for (final Cookie cookie : request.getCookies()) {
            if (cookieName.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
