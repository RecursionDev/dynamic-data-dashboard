package com.recursiondev.dashboard.exception;

import com.recursiondev.dashboard.dto.response.ErrorResponse;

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

    // Test 1: Resource not found

    @Test
    void testResourceNotFound() {

        ResponseEntity<ErrorResponse> response =
                handler.handleNotFound(
                        new ResourceNotFoundException(
                                "Dashboard not found"),
                        request
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Dashboard not found",
                response.getBody().getMessage()
        );
    }

    // Test 2: Bad request

    @Test
    void testBadRequest() {

        ResponseEntity<ErrorResponse> response =
                handler.handleBadRequest(
                        new BadRequestException(
                                "Invalid aggregation field"),
                        request
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );
    }

    // Test 3: Unauthorized access

    @Test
    void testAccessDenied() {

        ResponseEntity<ErrorResponse> response =
                handler.handleAccessDenied(
                        new AccessDeniedException(
                                "Access denied"),
                        request
                );

        assertEquals(
                HttpStatus.FORBIDDEN,
                response.getStatusCode()
        );
    }

    // Test 4: Authentication failure

    @Test
    void testAuthenticationFailure() {

        ResponseEntity<ErrorResponse> response =
                handler.handleAuthentication(
                        new BadCredentialsException(
                                "Invalid credentials"),
                        request
                );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                response.getStatusCode()
        );
    }

    // Test 5: Database constraint violation

    @Test
    void testDatabaseConstraintViolation() {

        ResponseEntity<ErrorResponse> response =
                handler.handleDataIntegrityViolation(
                        new DataIntegrityViolationException(
                                "Duplicate database record"),
                        request
                );

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Operation violates a database constraint",
                response.getBody().getMessage()
        );
    }

    // Test 6: Unexpected server error

    @Test
    void testGlobalException() {

        ResponseEntity<ErrorResponse> response =
                handler.handleGlobalException(
                        new RuntimeException(
                                "Internal sensitive details"),
                        request
                );

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertFalse(
                response.getBody().getMessage()
                        .contains("Internal sensitive details")
        );
    }

    // Test 7: Export failure

    @Test
    void testExportFailure() {

        ResponseEntity<ErrorResponse> response =
                handler.handleExportError(
                        new UncheckedIOException(
                                new IOException("Export failed")),
                        request
                );

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode()
        );
    }

    // Test 8: Error response structure

    @Test
    void testErrorResponseStructure() {

        ResponseEntity<ErrorResponse> response =
                handler.handleNotFound(
                        new ResourceNotFoundException(
                                "Resource not found"),
                        request
                );

        ErrorResponse body = response.getBody();

        assertNotNull(body);

        assertNotNull(body.getTimestamp());

        assertEquals(404, body.getStatus());

        assertEquals("Not Found", body.getError());

        assertEquals(
                "/api/dashboards",
                body.getPath()
        );

        assertNotNull(body.getValidationErrors());
    }
}