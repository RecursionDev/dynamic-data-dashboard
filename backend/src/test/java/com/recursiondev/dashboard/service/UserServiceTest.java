package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.ChangePasswordRequest;
import com.recursiondev.dashboard.dto.request.UpdateProfileRequest;
import com.recursiondev.dashboard.dto.response.UserResponse;
import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.enums.Role;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.exception.UnauthorizedException;
import com.recursiondev.dashboard.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(10L);
        sampleUser.setName("Alice Smith");
        sampleUser.setUsername("alice");
        sampleUser.setEmail("alice@example.com");
        sampleUser.setPassword("hashedPass");
        sampleUser.setRole(Role.ROLE_USER);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken("alice@example.com", null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("Should return current user profile from SecurityContext")
    void testGetCurrentUserProfile() {
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(sampleUser));

        UserResponse response = userService.getCurrentUserProfile();

        assertNotNull(response);
        assertEquals(10L, response.id());
        assertEquals("Alice Smith", response.name());
        assertEquals("alice@example.com", response.email());
        assertEquals(Role.ROLE_USER, response.role());
    }

    @Test
    @DisplayName("Should update user profile successfully")
    void testUpdateProfile_Success() {
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(sampleUser));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateProfileRequest request = new UpdateProfileRequest("Alice Johnson");
        UserResponse response = userService.updateProfile(request);

        assertNotNull(response);
        assertEquals("Alice Johnson", response.name());
        verify(userRepository).save(sampleUser);
    }

    @Test
    @DisplayName("Should change password successfully when current password matches")
    void testChangePassword_Success() {
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("oldSecretPass", "hashedPass")).thenReturn(true);
        when(passwordEncoder.matches("newSecurePass123", "hashedPass")).thenReturn(false);
        when(passwordEncoder.encode("newSecurePass123")).thenReturn("newHashedPass");

        ChangePasswordRequest request = new ChangePasswordRequest("oldSecretPass", "newSecurePass123");
        assertDoesNotThrow(() -> userService.changePassword(request));

        assertEquals("newHashedPass", sampleUser.getPassword());
        verify(userRepository).save(sampleUser);
    }

    @Test
    @DisplayName("Should throw BadRequestException when current password does not match")
    void testChangePassword_WrongCurrentPassword() {
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("wrongPass", "hashedPass")).thenReturn(false);

        ChangePasswordRequest request = new ChangePasswordRequest("wrongPass", "newSecurePass123");
        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> userService.changePassword(request));

        assertEquals("Current password does not match", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw BadRequestException when new password is identical to current password")
    void testChangePassword_SamePassword() {
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("samePassword", "hashedPass")).thenReturn(true);

        ChangePasswordRequest request = new ChangePasswordRequest("samePassword", "samePassword");
        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> userService.changePassword(request));

        assertEquals("New password cannot be the same as current password", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should delete current user successfully")
    void testDeleteCurrentUser_Success() {
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(sampleUser));

        assertDoesNotThrow(() -> userService.deleteCurrentUser());

        verify(userRepository).delete(sampleUser);
    }

    @Test
    @DisplayName("Should throw UnauthorizedException when no authenticated user in context")
    void testUnauthorizedUser() {
        SecurityContextHolder.clearContext();

        assertThrows(UnauthorizedException.class, () -> userService.getCurrentUserProfile());
    }

    @Test
    @DisplayName("Should return all users list")
    void testGetAllUsers() {
        when(userRepository.findAll()).thenReturn(List.of(sampleUser));

        List<UserResponse> list = userService.getAllUsers();

        assertNotNull(list);
        assertEquals(1, list.size());
        assertEquals("alice@example.com", list.get(0).email());
    }

    @Test
    @DisplayName("Should return user by ID")
    void testGetUserById() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(sampleUser));

        UserResponse response = userService.getUserById(10L);

        assertNotNull(response);
        assertEquals(10L, response.id());
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when user ID does not exist")
    void testGetUserByIdNotFound() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getUserById(999L));
    }
}
