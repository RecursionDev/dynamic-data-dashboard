package com.recursiondev.dashboard.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recursiondev.dashboard.dto.request.WidgetRequest;
import com.recursiondev.dashboard.dto.response.WidgetResponse;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.enums.WidgetType;
import com.recursiondev.dashboard.exception.GlobalExceptionHandler;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.service.WidgetConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class WidgetControllerTest {

    private static final String OWNER = "owner@example.com";

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private WidgetConfigService widgetService;

    @InjectMocks
    private WidgetController widgetController;

    private WidgetResponse sampleResponse;
    private WidgetRequest sampleRequest;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(widgetController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        sampleResponse = new WidgetResponse(
                1L,
                "Total Revenue KPI",
                WidgetType.KPI_CARD,
                5L,
                "ds-01",
                "dimension",
                "metricValue",
                AggregationType.SUM,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        sampleRequest = new WidgetRequest(
                "Total Revenue KPI",
                WidgetType.KPI_CARD,
                5L,
                "ds-01",
                "dimension",
                "metricValue",
                AggregationType.SUM
        );
    }

    private UsernamePasswordAuthenticationToken authenticatedUser() {
        return new UsernamePasswordAuthenticationToken(OWNER, "N/A");
    }

    @Test
    void createWidgetReturns201() throws Exception {
        when(widgetService.createWidget(any(WidgetRequest.class), eq(OWNER)))
                .thenReturn(sampleResponse);

        mockMvc.perform(post("/api/widgets")
                        .principal(authenticatedUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.title").value("Total Revenue KPI"));

        verify(widgetService).createWidget(any(WidgetRequest.class), eq(OWNER));
    }

    @Test
    void getWidgetsByDashboardReturnsList() throws Exception {
        when(widgetService.getWidgetsByDashboardId(5L, OWNER))
                .thenReturn(List.of(sampleResponse));

        mockMvc.perform(get("/api/widgets/dashboard/5")
                        .principal(authenticatedUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void getWidgetByIdReturns200() throws Exception {
        when(widgetService.getWidgetById(1L, OWNER)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/widgets/1")
                        .principal(authenticatedUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    void getWidgetByIdReturns404WhenNotFound() throws Exception {
        when(widgetService.getWidgetById(99L, OWNER))
                .thenThrow(new ResourceNotFoundException("Widget not found"));

        mockMvc.perform(get("/api/widgets/99")
                        .principal(authenticatedUser()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void deleteWidgetReturns200() throws Exception {
        doNothing().when(widgetService).deleteWidget(1L, OWNER);

        mockMvc.perform(delete("/api/widgets/1")
                        .principal(authenticatedUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(widgetService).deleteWidget(1L, OWNER);
    }
}
