package com.recursiondev.dashboard.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @RestController
    @RequestMapping("/test-errors")
    static class TestErrorController {

        record Payload(@NotBlank(message = "title is required") String title) {}

        @GetMapping("/not-found")
        String notFound() {
            throw new ResourceNotFoundException("Record missing");
        }

        @GetMapping("/unauthorized")
        String unauthorized() {
            throw new UnauthorizedException("Invalid token");
        }

        @GetMapping("/forbidden")
        String forbidden() {
            throw new AccessDeniedException("Forbidden resource");
        }

        @GetMapping("/bad-request")
        String badRequest() {
            throw new BadRequestException("Invalid query filter");
        }

        @GetMapping("/conflict")
        String conflict() {
            throw new DataIntegrityViolationException("Duplicate key");
        }

        @GetMapping("/param")
        String missingParam(@RequestParam String datasetId) {
            return datasetId;
        }

        @GetMapping("/items/{id}")
        Long typeMismatch(@PathVariable Long id) {
            return id;
        }

        @PostMapping("/validate")
        String validate(@Valid @RequestBody Payload payload) {
            return payload.title();
        }

        @GetMapping("/boom")
        String unexpected() {
            throw new RuntimeException("Unexpected failure");
        }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TestErrorController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("Should return 404 Not Found with structured JSON")
    void testResourceNotFound() throws Exception {
        mockMvc.perform(get("/test-errors/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Record missing"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @DisplayName("Should return 401 Unauthorized for UnauthorizedException")
    void testUnauthorized() throws Exception {
        mockMvc.perform(get("/test-errors/unauthorized"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Invalid token"));
    }

    @Test
    @DisplayName("Should return 403 Forbidden for AccessDeniedException")
    void testAccessDenied() throws Exception {
        mockMvc.perform(get("/test-errors/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    @DisplayName("Should return 400 Bad Request for malformed JSON body")
    void testMalformedJson() throws Exception {
        mockMvc.perform(post("/test-errors/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Malformed or unreadable JSON request body"));
    }

    @Test
    @DisplayName("Should return 400 Validation Error with field errors map")
    void testValidationErrors() throws Exception {
        mockMvc.perform(post("/test-errors/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.errors.title").value("title is required"));
    }

    @Test
    @DisplayName("Should return 400 Bad Request for missing query parameter")
    void testMissingRequestParameter() throws Exception {
        mockMvc.perform(get("/test-errors/param"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Required request parameter 'datasetId' is missing"));
    }

    @Test
    @DisplayName("Should return 400 Bad Request for path variable type mismatch")
    void testTypeMismatch() throws Exception {
        mockMvc.perform(get("/test-errors/items/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'id'"));
    }

    @Test
    @DisplayName("Should return 409 Conflict for DataIntegrityViolationException")
    void testDataIntegrityViolation() throws Exception {
        mockMvc.perform(get("/test-errors/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    @DisplayName("Should return 500 Internal Server Error for unhandled exceptions")
    void testUnexpectedException() throws Exception {
        mockMvc.perform(get("/test-errors/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("Unexpected failure"));
    }
}
