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
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    /**
     * Keeps track of the last time a given user called login.
     * Key = username, Value = time of last successful login attempt (accepted or
     * rejected).
     */
    private final Map<String, Instant> lastLoginAttemptByUser = new ConcurrentHashMap<>();

    /**
     * Minimum gap between two login calls from the same user.
     */
    private static final Duration MIN_LOGIN_GAP = Duration.ofSeconds(5);

    @Value("${app.auth.jwt-secret:change-me-dev-secret-change-me-dev-secret}")
    private String jwtSecret;

    @Value("${app.auth.jwt-expiration-minutes:720}")
    private long jwtExpirationMinutes;

    @Transactional
    public LoginResponse register(CreateUserRequest req, String rawPassword) {

        if (userRepository.existsByUsername(req.getUsername())) {
            throw new RuntimeException("Username already exists");
        }
        if (userRepository.existsByPhoneNumber(req.getPhoneNumber())) {
            throw new RuntimeException("Phone number already exists");
        }
        if (!passwordValidation(rawPassword)) {
            throw new RuntimeException("Password is not as per standards");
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
        // Simple per-user throttling: do not allow repeated login calls within
        // MIN_LOGIN_GAP
        Instant now = Instant.now();
        String username = req.getUsername();
        Instant lastAttempt = lastLoginAttemptByUser.get(username);
        if (lastAttempt != null && Duration.between(lastAttempt, now).compareTo(MIN_LOGIN_GAP) < 0) {
            throw new RuntimeException("Too many requests. Please wait a few seconds before trying again.");
        }
        // Record this attempt time (even if credentials are wrong)
        lastLoginAttemptByUser.put(username, now);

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
                .displayName(user.getDisplayName())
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

    private boolean passwordValidation(String rawPassword) {
        String regex = "^(?=.*[0-9])(?=.*[A-Z])(?=.*[@#$%^&+=]).{5,}$";
        return rawPassword.matches(regex);
    }

    /**
     * Validate JWT token and extract user information
     * @param token JWT token string
     * @return AuthUserDto if token is valid, null otherwise
     */
    public AuthUserDto validateToken(String token) {
        try {
            byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
            
            var claims = Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(keyBytes))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            UUID userId = UUID.fromString(claims.getSubject());
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            return toAuthUser(user);
        } catch (Exception e) {
            return null;
        }
    }
}
