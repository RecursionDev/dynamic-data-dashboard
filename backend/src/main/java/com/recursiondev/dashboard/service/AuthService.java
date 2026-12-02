package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.*;
import com.recursiondev.dashboard.dto.response.*;
import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.exception.UnauthorizedException;
import com.recursiondev.dashboard.repository.UserRepository;
import com.recursiondev.dashboard.security.JwtService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

@Service
public class AuthService {

    private static final String BEARER_PREFIX = "Bearer ";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse signup(SignupRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Email already registered"
            );
        }

        User user = new User();
        user.setName(request.username().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(
                passwordEncoder.encode(request.password())
        );

        userRepository.save(user);

        String token = jwtService.generateToken(user.getEmail());

        return new AuthResponse(
                "Registration successful",
                token,
                "Bearer"
        );
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        User user = userRepository
                .findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Invalid email or password"
                        )
                );

        if (!passwordEncoder.matches(
                request.password(),
                user.getPassword()
        )) {
            throw new IllegalArgumentException(
                    "Invalid email or password"
            );
        }

        String token = jwtService.generateToken(user.getEmail());

        return new AuthResponse(
                "Login successful",
                token,
                "Bearer"
        );
    }

    public AuthResponse refreshToken(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        if (token == null || !jwtService.isTokenValid(token)) {
            throw new UnauthorizedException("Invalid or expired JWT token");
        }

        String email = jwtService.extractEmail(token);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("User account no longer exists"));

        String newToken = jwtService.generateToken(user.getEmail());
        return new AuthResponse(
                "Token refreshed successfully",
                newToken,
                "Bearer"
        );
    }

    public AuthTokenValidationResponse validateToken(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        if (token == null || !jwtService.isTokenValid(token)) {
            return new AuthTokenValidationResponse(false, null, null);
        }

        String email = jwtService.extractEmail(token);
        if (!userRepository.existsByEmail(email)) {
            return new AuthTokenValidationResponse(false, null, null);
        }

        Date expiration = jwtService.extractExpiration(token);
        LocalDateTime expiresAt = expiration != null
                ? LocalDateTime.ofInstant(expiration.toInstant(), ZoneId.systemDefault())
                : null;

        return new AuthTokenValidationResponse(true, email, expiresAt);
    }

    private String extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }
}
