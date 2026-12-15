package com.recursiondev.dashboard.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recursiondev.dashboard.dto.request.ChangePasswordRequest;
import com.recursiondev.dashboard.dto.request.LoginRequest;
import com.recursiondev.dashboard.dto.request.SignupRequest;
import com.recursiondev.dashboard.dto.request.UpdateProfileRequest;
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
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("End-to-end auth flow: signup, login, validate, refresh, profile update, and password change")
    void testEndToEndAuthAndUserLifecycle() throws Exception {
        SignupRequest signup = new SignupRequest("Jainil Patel", "integration.user@axlero.com", "StrongPass@123");

        MvcResult signupResult = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signup)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Registration successful"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode signupJson = objectMapper.readTree(signupResult.getResponse().getContentAsString());
        String token = signupJson.get("token").asText();
        assertNotNull(token);

        mockMvc.perform(get("/api/auth/validate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.email").value("integration.user@axlero.com"))
                .andExpect(jsonPath("$.expiresAt").isNotEmpty());

        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String refreshedToken = objectMapper.readTree(refreshResult.getResponse().getContentAsString())
                .get("token").asText();

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + refreshedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jainil Patel"))
                .andExpect(jsonPath("$.email").value("integration.user@axlero.com"));

        UpdateProfileRequest updateProfile = new UpdateProfileRequest("Jainil Updated");
        mockMvc.perform(put("/api/users/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + refreshedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateProfile)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jainil Updated"));

        ChangePasswordRequest changePassword = new ChangePasswordRequest("StrongPass@123", "NewStrongPass@456");
        mockMvc.perform(put("/api/users/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + refreshedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(changePassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        LoginRequest newLogin = new LoginRequest("integration.user@axlero.com", "NewStrongPass@456");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Login successful"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
