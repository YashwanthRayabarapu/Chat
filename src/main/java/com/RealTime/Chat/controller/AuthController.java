package com.RealTime.Chat.controller;

import com.RealTime.Chat.model.AuthUserDto;
import com.RealTime.Chat.model.CreateUserRequest;
import com.RealTime.Chat.model.LoginRequest;
import com.RealTime.Chat.model.LoginResponse;
import com.RealTime.Chat.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Value("${app.auth.cookie-name:chat_token}")
    private String cookieName;

    @Value("${app.auth.cookie-max-age-seconds:43200}") // 12 hours default
    private int cookieMaxAge;

    @Value("${app.auth.cookie-secure:false}") // Set to true in production with HTTPS
    private boolean cookieSecure;

    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(
            @RequestBody final RegisterRequestBody body,
            final HttpServletResponse response
    ) {
        final CreateUserRequest userReq = new CreateUserRequest();
        userReq.setPhoneNumber(body.phoneNumber());
        userReq.setUsername(body.username());
        userReq.setDisplayName(body.displayName());
        userReq.setEmail(body.email());
        userReq.setAvatarUrl(body.avatarUrl());

        final LoginResponse resp = authService.register(userReq, body.password());

        // Set httpOnly, secure cookie with token
        setAuthCookie(response, resp.getToken());

        // Return response without token in body for security
        return ResponseEntity.ok(new LoginResponse(resp.getUser(), null));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody final LoginRequest req,
            final HttpServletResponse response
    ) {
        final LoginResponse resp = authService.login(req);

        // Set httpOnly, secure cookie with token
        setAuthCookie(response, resp.getToken());

        // Return response without token in body for security
        return ResponseEntity.ok(new LoginResponse(resp.getUser(), null));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthUserDto> getCurrentUser(final HttpServletRequest request) {
        final String token = getTokenFromCookie(request);

        if (token == null) {
            return ResponseEntity.status(401).build();
        }

        final AuthUserDto user = authService.validateToken(token);

        if (user == null) {
            return ResponseEntity.status(401).build();
        }

        return ResponseEntity.ok(user);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(final HttpServletRequest request, final HttpServletResponse response) {
        authService.markOffline(getTokenFromCookie(request));
        // Clear the auth cookie
        final Cookie cookie = new Cookie(cookieName, null);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/");
        cookie.setMaxAge(0); // Delete cookie
        response.addCookie(cookie);

        return ResponseEntity.ok().build();
    }

    /**
     * Set authentication cookie with httpOnly and secure flags
     */
    private void setAuthCookie(final HttpServletResponse response, final String token) {
        final Cookie cookie = new Cookie(cookieName, token);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/");
        cookie.setMaxAge(cookieMaxAge);
        cookie.setAttribute("SameSite", "Lax"); // CSRF protection
        response.addCookie(cookie);
    }

    /**
     * Extract JWT token from httpOnly cookie
     */
    private String getTokenFromCookie(final HttpServletRequest request) {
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

    public record RegisterRequestBody(
            String phoneNumber,
            String username,
            String displayName,
            String email,
            String avatarUrl,
            String password
    ) {
    }
}


