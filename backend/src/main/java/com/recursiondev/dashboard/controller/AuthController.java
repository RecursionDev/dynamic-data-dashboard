package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.LoginRequest;
import com.recursiondev.dashboard.dto.request.SignupRequest;
import com.recursiondev.dashboard.dto.response.AuthResponse;
import com.recursiondev.dashboard.dto.response.AuthTokenValidationResponse;
import com.recursiondev.dashboard.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "User signup, login, token refresh, and JWT validation")
public class AuthController {

    private static final String ACCESS_COOKIE = "access_token";

    private final AuthService authService;

    @Value("${app.cookie.secure:false}")
    private boolean secureCookie;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/csrf")
    @Operation(summary = "Initialize the CSRF cookie for browser requests")
    public ResponseEntity<Void> csrf(CsrfToken csrfToken) {
        csrfToken.getToken();
        return ResponseEntity.noContent().build();
    }

    @PostMapping({"/signup", "/register"})
    @Operation(summary = "Register a new user account")
    public ResponseEntity<AuthResponse> signup(
            @Valid @RequestBody SignupRequest request
    ) {
        AuthResponse result = authService.signup(request);
        return issueCookie(result);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user credentials")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        AuthResponse result = authService.login(request);
        return issueCookie(result);
    }

    @PostMapping("/refresh")
    @Operation(
            summary = "Refresh the current JWT token",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<AuthResponse> refreshToken(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorizationHeader,
            @CookieValue(value = ACCESS_COOKIE, required = false)
            String cookieToken
    ) {
        AuthResponse result = authService.refreshToken(
                resolveAuthorization(authorizationHeader, cookieToken)
        );
        return issueCookie(result);
    }

    @GetMapping("/validate")
    @Operation(
            summary = "Validate the current JWT token",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<AuthTokenValidationResponse> validateToken(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorizationHeader,
            @CookieValue(value = ACCESS_COOKIE, required = false)
            String cookieToken
    ) {
        return ResponseEntity.ok(authService.validateToken(
                resolveAuthorization(authorizationHeader, cookieToken)
        ));
    }

    @PostMapping("/logout")
    @Operation(summary = "Clear the browser authentication cookie")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                ResponseCookie.from(ACCESS_COOKIE, "")
                        .httpOnly(true)
                        .secure(secureCookie)
                        .path("/")
                        .sameSite("Lax")
                        .maxAge(Duration.ZERO)
                        .build()
                        .toString()
        );
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<AuthResponse> issueCookie(AuthResponse result) {
        ResponseCookie cookie = ResponseCookie.from(ACCESS_COOKIE, result.token())
                .httpOnly(true)
                .secure(secureCookie)
                .path("/")
                .sameSite("Lax")
                .maxAge(Duration.ofHours(1))
                .build();

        AuthResponse safeResponse = new AuthResponse(
                result.message(),
                null,
                "Cookie"
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(safeResponse);
    }

    private String resolveAuthorization(
            String authorizationHeader,
            String cookieToken
    ) {
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            return authorizationHeader;
        }

        if (cookieToken != null && !cookieToken.isBlank()) {
            return "Bearer " + cookieToken;
        }

        return null;
    }
}
