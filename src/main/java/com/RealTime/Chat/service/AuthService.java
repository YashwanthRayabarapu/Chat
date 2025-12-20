package com.RealTime.Chat.service;

import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.model.AuthUserDto;
import com.RealTime.Chat.model.CreateUserRequest;
import com.RealTime.Chat.model.LoginRequest;
import com.RealTime.Chat.model.LoginResponse;
import com.RealTime.Chat.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.auth.jwt-secret:change-me-dev-secret-change-me-dev-secret}")
    private String jwtSecret;

    @Value("${app.auth.jwt-expiration-minutes:720}")
    private long jwtExpirationMinutes;

    @Transactional
    public LoginResponse register(CreateUserRequest req, String rawPassword) {
        // Reuse existing user creation logic but attach credentials
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new RuntimeException("Username already exists");
        }
        if (userRepository.existsByPhoneNumber(req.getPhoneNumber())) {
            throw new RuntimeException("Phone number already exists");
        }

        User user = User.builder()
                .phoneNumber(req.getPhoneNumber())
                .username(req.getUsername())
                .displayName(req.getDisplayName())
                .createdAt(java.time.LocalDateTime.now())
                .online(false)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .build();

        userRepository.save(user);

        AuthUserDto authUser = toAuthUser(user);
        String token = generateToken(user.getId(), authUser.getUsername(), authUser.getRoles());
        return new LoginResponse(authUser, token);
    }

    public LoginResponse login(LoginRequest req) {
        User user = userRepository.findByUsername(req.getUsername())
                .orElseThrow(() -> new RuntimeException("Invalid username or password"));

        if (user.getPasswordHash() == null ||
                !passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new RuntimeException("Invalid username or password");
        }

        AuthUserDto authUser = toAuthUser(user);
        String token = generateToken(user.getId(), authUser.getUsername(), authUser.getRoles());
        return new LoginResponse(authUser, token);
    }

    private AuthUserDto toAuthUser(User user) {
        return AuthUserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                // For now everyone is a regular USER; this can be extended later.
                .roles(List.of("USER"))
                .build();
    }

    private String generateToken(UUID userId, String username, List<String> roles) {
        Instant now = Instant.now();
        Instant expiry = now.plus(jwtExpirationMinutes, ChronoUnit.MINUTES);

        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);

        return Jwts.builder()
                .subject(userId.toString())
                .claim("username", username)
                .claim("roles", roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(Keys.hmacShaKeyFor(keyBytes))
                .compact();
    }
}
