package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.LoginRequest;
import com.recursiondev.dashboard.dto.request.SignupRequest;
import com.recursiondev.dashboard.dto.response.AuthResponse;
import com.recursiondev.dashboard.dto.response.AuthTokenValidationResponse;
import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.exception.UnauthorizedException;
import com.recursiondev.dashboard.repository.UserRepository;
import com.recursiondev.dashboard.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setName("John Doe");
        sampleUser.setEmail("john@example.com");
        sampleUser.setPassword("encodedPassword123");
    }

    @Test
    @DisplayName("Signup: Should register a new user and return JWT token")
    void testSignupSuccess() {
        SignupRequest request = new SignupRequest("John Doe", "John@Example.com", "Password@123");

        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password@123")).thenReturn("encodedPassword123");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(jwtService.generateToken("john@example.com")).thenReturn("mock-jwt-token");

        AuthResponse response = authService.signup(request);

        assertNotNull(response);
        assertEquals("Registration successful", response.message());
        assertEquals("mock-jwt-token", response.token());
        assertEquals("Bearer", response.tokenType());

        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    @DisplayName("Signup: Should throw exception when email is already registered")
    void testSignupDuplicateEmailThrowsException() {
        SignupRequest request = new SignupRequest("John Doe", "john@example.com", "Password@123");

        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> authService.signup(request)
        );

        assertEquals("Email already registered", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Login: Should authenticate user with valid credentials and return JWT token")
    void testLoginSuccess() {
        LoginRequest request = new LoginRequest("john@example.com", "Password@123");

        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("Password@123", "encodedPassword123")).thenReturn(true);
        when(jwtService.generateToken("john@example.com")).thenReturn("mock-jwt-token");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("Login successful", response.message());
        assertEquals("mock-jwt-token", response.token());
        assertEquals("Bearer", response.tokenType());
    }

    @Test
    @DisplayName("Login: Should throw exception when password is incorrect")
    void testLoginInvalidPasswordThrowsException() {
        LoginRequest request = new LoginRequest("john@example.com", "WrongPassword");

        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("WrongPassword", "encodedPassword123")).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> authService.login(request)
        );

        assertEquals("Invalid email or password", exception.getMessage());
    }

    @Test
    @DisplayName("Login: Should throw exception when user email is not found")
    void testLoginUserNotFoundThrowsException() {
        LoginRequest request = new LoginRequest("unknown@example.com", "Password@123");

        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> authService.login(request)
        );

        assertEquals("Invalid email or password", exception.getMessage());
    }

    @Test
    @DisplayName("Refresh: Should issue new JWT token for valid Bearer header")
    void testRefreshTokenSuccess() {
        when(jwtService.isTokenValid("old-token")).thenReturn(true);
        when(jwtService.extractEmail("old-token")).thenReturn("john@example.com");
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(sampleUser));
        when(jwtService.generateToken("john@example.com")).thenReturn("new-jwt-token");

        AuthResponse response = authService.refreshToken("Bearer old-token");

        assertEquals("Token refreshed successfully", response.message());
        assertEquals("new-jwt-token", response.token());
        assertEquals("Bearer", response.tokenType());
    }

    @Test
    @DisplayName("Refresh: Should throw UnauthorizedException when header is missing or token invalid")
    void testRefreshTokenUnauthorized() {
        assertThrows(UnauthorizedException.class, () -> authService.refreshToken(null));
        assertThrows(UnauthorizedException.class, () -> authService.refreshToken("Basic abc"));

        when(jwtService.isTokenValid("bad-token")).thenReturn(false);
        assertThrows(UnauthorizedException.class, () -> authService.refreshToken("Bearer bad-token"));
    }

    @Test
    @DisplayName("Validate: Should return valid=true and metadata for active user token")
    void testValidateTokenValid() {
        Date futureDate = new Date(System.currentTimeMillis() + 3600_000);
        when(jwtService.isTokenValid("good-token")).thenReturn(true);
        when(jwtService.extractEmail("good-token")).thenReturn("john@example.com");
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);
        when(jwtService.extractExpiration("good-token")).thenReturn(futureDate);

        AuthTokenValidationResponse response = authService.validateToken("Bearer good-token");

        assertTrue(response.valid());
        assertEquals("john@example.com", response.email());
        assertNotNull(response.expiresAt());
    }

    @Test
    @DisplayName("Validate: Should return valid=false when token is missing or invalid")
    void testValidateTokenInvalid() {
        AuthTokenValidationResponse missing = authService.validateToken(null);
        assertFalse(missing.valid());
        assertNull(missing.email());

        when(jwtService.isTokenValid("bad-token")).thenReturn(false);
        AuthTokenValidationResponse invalid = authService.validateToken("Bearer bad-token");
        assertFalse(invalid.valid());
    }
}
