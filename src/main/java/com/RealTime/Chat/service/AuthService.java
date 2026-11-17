package com.RealTime.Chat.service;

import com.RealTime.Chat.entity.User;
import com.RealTime.Chat.model.AuthUserDto;
import com.RealTime.Chat.model.CreateUserRequest;
import com.RealTime.Chat.model.LoginRequest;
import com.RealTime.Chat.model.LoginResponse;
import com.RealTime.Chat.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PresenceService presenceService;

    @Value("${app.auth.jwt-secret}")
    private String jwtSecret;

    @Value("${app.auth.jwt-expiration-minutes:720}")
    private long jwtExpirationMinutes;

    @PostConstruct
    void validateJwtConfiguration() {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "app.auth.jwt-secret must be configured with at least 32 UTF-8 bytes"
            );
        }
    }

    @Transactional
    public LoginResponse register(final CreateUserRequest req, final String rawPassword) {
        final String email = normalizeEmail(req.getEmail());
        if (email == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
        }
        if (req.getDisplayName() == null || req.getDisplayName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name is required");
        }
        if (!passwordValidation(rawPassword)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must be between 12 and 72 characters"
            );
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with that email already exists");
        }
        if (req.getAvatarUrl() != null && req.getAvatarUrl().length() > 200_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile picture is too large");
        }

        final String username = resolveUsername(req.getUsername(), email);
        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }

        final String phone = blankToNull(req.getPhoneNumber());
        if (phone != null && userRepository.existsByPhoneNumber(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number already exists");
        }

        final User user = User.builder()
                .email(email)
                .phoneNumber(phone)
                .username(username)
                .displayName(req.getDisplayName().trim())
                .avatarUrl(blankToNull(req.getAvatarUrl()))
                .createdAt(LocalDateTime.now())
                .online(true)
                .lastSeenAt(LocalDateTime.now())
                .passwordHash(passwordEncoder.encode(rawPassword))
                .build();

        userRepository.save(user);
        presenceService.setOnline(user.getId(), true);

        final AuthUserDto authUser = toAuthUser(user);
        final String token = generateToken(user.getId(), authUser.getUsername(), authUser.getRoles());
        return new LoginResponse(authUser, token);
    }

    public LoginResponse login(final LoginRequest req) {
        if (req == null || req.getPassword() == null || req.getPassword().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        final User user = findForLogin(req);
        if (user.getPasswordHash() == null || !passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        presenceService.setOnline(user.getId(), true);
        final AuthUserDto authUser = toAuthUser(user);
        final String token = generateToken(user.getId(), authUser.getUsername(), authUser.getRoles());
        return new LoginResponse(authUser, token);
    }

    public void markOffline(final String token) {
        final AuthUserDto user = validateToken(token);
        if (user != null) {
            presenceService.setOnline(user.getId(), false);
        }
    }

    private User findForLogin(final LoginRequest req) {
        if (req.getEmail() != null && !req.getEmail().isBlank()) {
            final String email = normalizeEmail(req.getEmail());
            return userRepository.findByEmailIgnoreCase(email)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        }
        if (req.getUsername() != null && !req.getUsername().isBlank()) {
            return userRepository.findByUsername(req.getUsername().trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
    }

    private String resolveUsername(final String requested, final String email) {
        String base = requested == null ? "" : requested.trim();
        if (base.isBlank()) {
            final int at = email.indexOf('@');
            base = email.substring(0, at).replaceAll("[^a-zA-Z0-9]", "");
        }
        if (base.length() < 3) {
            base = "user";
        }
        String candidate = base;
        int suffix = 1;
        while (userRepository.existsByUsername(candidate)) {
            candidate = base + suffix++;
        }
        return candidate;
    }

    private AuthUserDto toAuthUser(final User user) {
        return AuthUserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .displayName(displayName(user))
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .online(user.isOnline())
                .roles(List.of("USER"))
                .build();
    }

    private String displayName(final User user) {
        if (user.getDisplayName() != null && !user.getDisplayName().isBlank()) {
            return user.getDisplayName();
        }
        return user.getUsername();
    }

    private String generateToken(final UUID userId, final String username, final List<String> roles) {
        final Instant now = Instant.now();
        final Instant expiry = now.plus(jwtExpirationMinutes, ChronoUnit.MINUTES);
        final byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);

        return Jwts.builder()
                .subject(userId.toString())
                .claim("username", username)
                .claim("roles", roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(Keys.hmacShaKeyFor(keyBytes))
                .compact();
    }

    private boolean passwordValidation(final String rawPassword) {
        return rawPassword != null && rawPassword.length() >= 12 && rawPassword.length() <= 72;
    }

    private String normalizeEmail(final String email) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String blankToNull(final String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public AuthUserDto validateToken(final String token) {
        try {
            final byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
            final var claims = Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(keyBytes))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            final UUID userId = UUID.fromString(claims.getSubject());
            final User user = userRepository.findById(userId).orElse(null);
            if (user == null) {
                return null;
            }
            return toAuthUser(user);
        } catch (final JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
