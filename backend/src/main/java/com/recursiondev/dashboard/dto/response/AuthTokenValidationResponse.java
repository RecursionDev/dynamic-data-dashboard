package com.recursiondev.dashboard.dto.response;

import java.time.LocalDateTime;

public record AuthTokenValidationResponse(
        boolean valid,
        String email,
        LocalDateTime expiresAt
) {}
