package com.recursiondev.dashboard.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.GlobalExceptionHandler;
import com.recursiondev.dashboard.service.MetricService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class MetricControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private MetricService metricService;

    @InjectMocks
    private MetricController metricController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(metricController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("POST /api/metrics: Generates grouped aggregation results")
    void testGenerateMetric() throws Exception {
        DashboardQueryRequest request = new DashboardQueryRequest("sales-q4", "dimension", "metricValue", AggregationType.SUM);
        request.setWorkspaceId(1L);

        when(metricService.generateMetric(any(DashboardQueryRequest.class))).thenReturn(List.of(
                new MetricResult("North", 4500.0, 3L),
                new MetricResult("South", 2300.0, 2L)
        ));

        mockMvc.perform(post("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Metrics generated successfully"))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].groupKey").value("North"))
                .andExpect(jsonPath("$.data[0].value").value(4500.0));
    }

    @Test
    @DisplayName("POST /api/metrics: Returns 400 Bad Request when validation fails")
    void testGenerateMetricInvalid() throws Exception {
        DashboardQueryRequest missingFields = new DashboardQueryRequest();

        mockMvc.perform(post("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingFields)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"));

        DashboardQueryRequest badField = new DashboardQueryRequest("sales-q4", "bad", "metricValue", AggregationType.SUM);
        badField.setWorkspaceId(1L);
        when(metricService.generateMetric(any(DashboardQueryRequest.class)))
                .thenThrow(new BadRequestException("Invalid groupByField"));

        mockMvc.perform(post("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badField)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid groupByField"));
    }

    @Test
    @DisplayName("GET /api/metrics/kpi: Returns computed KPI value")
    void testGetKpi() throws Exception {
        when(metricService.computeKpi(1L, "sales-q4", "metricValue", AggregationType.SUM))
                .thenReturn(new MetricResult("TOTAL", 12000.0, 10L));

        mockMvc.perform(get("/api/metrics/kpi")
                        .param("workspaceId", "1")
                        .param("datasetId", "sales-q4")
                        .param("aggregationType", "SUM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.groupKey").value("TOTAL"))
                .andExpect(jsonPath("$.data.value").value(12000.0));
    }

    @Test
    @DisplayName("GET /api/metrics/summary: Returns all summary aggregations")
    void testGetSummary() throws Exception {
        Map<String, Double> summary = new LinkedHashMap<>();
        summary.put("SUM", 1000.0);
        summary.put("AVG", 250.0);
        summary.put("COUNT", 4.0);
        summary.put("MIN", 100.0);
        summary.put("MAX", 500.0);

        when(metricService.getSummaryMetrics(1L, "sales-q4", "metricValue")).thenReturn(summary);

        mockMvc.perform(get("/api/metrics/summary")
                        .param("workspaceId", "1")
                        .param("datasetId", "sales-q4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.SUM").value(1000.0))
                .andExpect(jsonPath("$.data.MAX").value(500.0));
    }

    @Test
    @DisplayName("GET /api/metrics/chart: Returns chart-grouped metric series")
    void testGetChartData() throws Exception {
        when(metricService.computeChartData(1L, "sales-q4", "dimension", "metricValue", AggregationType.AVG))
                .thenReturn(List.of(new MetricResult("Books", 320.0, 4L)));

        mockMvc.perform(get("/api/metrics/chart")
                        .param("workspaceId", "1")
                        .param("datasetId", "sales-q4")
                        .param("groupByField", "dimension")
                        .param("aggregationType", "AVG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].groupKey").value("Books"))
                .andExpect(jsonPath("$.data[0].value").value(320.0));
    }
}
