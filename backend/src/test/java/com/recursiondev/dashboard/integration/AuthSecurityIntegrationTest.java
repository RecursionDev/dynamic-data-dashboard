package com.recursiondev.dashboard.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recursiondev.dashboard.dto.request.ChangePasswordRequest;
import com.recursiondev.dashboard.dto.request.LoginRequest;
import com.recursiondev.dashboard.dto.request.SignupRequest;
import com.recursiondev.dashboard.dto.request.UpdateProfileRequest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Protected user endpoint rejects unauthenticated requests")
    void testProtectedEndpointRejectsUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("End-to-end cookie auth flow with CSRF and Bearer compatibility")
    void testEndToEndAuthAndUserLifecycle() throws Exception {
        SignupRequest signup = new SignupRequest(
                "Jainil Patel", "integration.user@axlero.com", "StrongPass@123"
        );

        MvcResult signupResult = mockMvc.perform(post("/api/auth/signup")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signup)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Registration successful"))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.tokenType").value("Cookie"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("HttpOnly")))
                .andReturn();

        Cookie accessCookie = signupResult.getResponse().getCookie("access_token");
        assertNotNull(accessCookie, "Signup should issue an access_token cookie");
        assertTrue(accessCookie.isHttpOnly());

        // Cookie-based token validation.
        mockMvc.perform(get("/api/auth/validate").cookie(accessCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.email").value("integration.user@axlero.com"))
                .andExpect(jsonPath("$.expiresAt").isNotEmpty());

        // Bearer-token compatibility remains supported.
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessCookie.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("integration.user@axlero.com"));

        // Refresh using the HttpOnly cookie.
        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .with(csrf())
                        .cookie(accessCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.tokenType").value("Cookie"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("HttpOnly")))
                .andReturn();

        Cookie refreshedCookie = refreshResult.getResponse().getCookie("access_token");
        assertNotNull(refreshedCookie, "Refresh should issue a new access_token cookie");

        mockMvc.perform(get("/api/users/me").cookie(refreshedCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jainil Patel"))
                .andExpect(jsonPath("$.email").value("integration.user@axlero.com"));

        UpdateProfileRequest updateProfile = new UpdateProfileRequest("Jainil Updated");
        mockMvc.perform(put("/api/users/profile")
                        .with(csrf())
                        .cookie(refreshedCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateProfile)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jainil Updated"));

        ChangePasswordRequest changePassword = new ChangePasswordRequest(
                "StrongPass@123", "NewStrongPass@456"
        );
        mockMvc.perform(put("/api/users/password")
                        .with(csrf())
                        .cookie(refreshedCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(changePassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        LoginRequest newLogin = new LoginRequest(
                "integration.user@axlero.com", "NewStrongPass@456"
        );
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Login successful"))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.tokenType").value("Cookie"))
                .andReturn();

        Cookie loginCookie = loginResult.getResponse().getCookie("access_token");
        assertNotNull(loginCookie, "Login should issue an access_token cookie");

        mockMvc.perform(get("/api/users/me").cookie(loginCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("integration.user@axlero.com"));
    }
}
