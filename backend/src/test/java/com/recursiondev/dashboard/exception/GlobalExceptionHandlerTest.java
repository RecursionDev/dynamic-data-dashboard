package com.recursiondev.dashboard.exception;

import com.recursiondev.dashboard.dto.response.ErrorResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import java.io.IOException;
import java.io.UncheckedIOException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest();
        request.setRequestURI("/api/dashboards");
    }

    @Test
    void testResourceNotFound() {
        ResponseEntity<ErrorResponse> response = handler.handleNotFound(
                new ResourceNotFoundException("Dashboard not found"),
                request
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Dashboard not found", response.getBody().getMessage());
    }

    @Test
    void testEntityNotFound() {
        ResponseEntity<ErrorResponse> response = handler.handleNotFound(
                new EntityNotFoundException("Workspace not found or access denied"),
                request
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Workspace not found or access denied", response.getBody().getMessage());
    }

    @Test
    void testBadRequest() {
        ResponseEntity<ErrorResponse> response = handler.handleBadRequest(
                new BadRequestException("Invalid aggregation field"),
                request
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void testUnauthorizedException() {
        ResponseEntity<ErrorResponse> response = handler.handleUnauthorizedException(
                new UnauthorizedException("Invalid or expired JWT token"),
                request
        );

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid or expired JWT token", response.getBody().getMessage());
    }

    @Test
    void testAccessDenied() {
        ResponseEntity<ErrorResponse> response = handler.handleAccessDenied(
                new AccessDeniedException("Access denied"),
                request
        );

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    void testAuthenticationFailure() {
        ResponseEntity<ErrorResponse> response = handler.handleAuthentication(
                new BadCredentialsException("Invalid credentials"),
                request
        );

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    void testDatabaseConstraintViolation() {
        ResponseEntity<ErrorResponse> response = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException("Duplicate database record"),
                request
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Operation violates a database constraint", response.getBody().getMessage());
    }

    @Test
    void testGlobalException() {
        ResponseEntity<ErrorResponse> response = handler.handleGlobalException(
                new RuntimeException("Internal sensitive details"),
                request
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().getMessage().contains("Internal sensitive details"));
    }

    @Test
    void testExportFailure() {
        ResponseEntity<ErrorResponse> response = handler.handleExportError(
                new UncheckedIOException(new IOException("Export failed")),
                request
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    void testErrorResponseStructure() {
        ResponseEntity<ErrorResponse> response = handler.handleNotFound(
                new ResourceNotFoundException("Resource not found"),
                request
        );

        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertNotNull(body.getTimestamp());
        assertEquals(404, body.getStatus());
        assertEquals("Not Found", body.getError());
        assertEquals("/api/dashboards", body.getPath());
        assertNotNull(body.getValidationErrors());
    }
}
