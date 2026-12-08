package com.recursiondev.dashboard.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recursiondev.dashboard.dto.request.MetricRequest;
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
        MetricRequest request = new MetricRequest();
        request.setDatasetId("sales-q4");
        request.setMetric("revenue");
        request.setGroupBy("dimension");
        request.setAggregationType(AggregationType.SUM);

        when(metricService.generateMetricResults(any(MetricRequest.class))).thenReturn(List.of(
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
    @DisplayName("POST /api/metrics: Returns 400 Bad Request when datasetId missing or validation fails")
    void testGenerateMetricInvalid() throws Exception {
        MetricRequest missingFields = new MetricRequest();

        mockMvc.perform(post("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingFields)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));

        MetricRequest missingDataset = new MetricRequest();
        missingDataset.setMetric("revenue");
        missingDataset.setGroupBy("dimension");
        when(metricService.generateMetricResults(any(MetricRequest.class)))
                .thenThrow(new BadRequestException("datasetId is required for metric generation"));

        mockMvc.perform(post("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingDataset)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("datasetId is required for metric generation"));
    }

    @Test
    @DisplayName("GET /api/metrics/kpi: Returns computed KPI value")
    void testGetKpi() throws Exception {
        when(metricService.computeKpi("sales-q4", "metricValue", AggregationType.SUM))
                .thenReturn(new MetricResult("TOTAL", 12000.0, 10L));

        mockMvc.perform(get("/api/metrics/kpi")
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

        when(metricService.getSummaryMetrics("sales-q4", "metricValue")).thenReturn(summary);

        mockMvc.perform(get("/api/metrics/summary").param("datasetId", "sales-q4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.SUM").value(1000.0))
                .andExpect(jsonPath("$.data.MAX").value(500.0));
    }

    @Test
    @DisplayName("GET /api/metrics/chart: Returns chart-grouped metric series")
    void testGetChartData() throws Exception {
        when(metricService.computeChartData("sales-q4", "dimension", "metricValue", AggregationType.AVG))
                .thenReturn(List.of(new MetricResult("Books", 320.0, 4L)));

        mockMvc.perform(get("/api/metrics/chart")
                        .param("datasetId", "sales-q4")
                        .param("groupByField", "dimension")
                        .param("aggregationType", "AVG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].groupKey").value("Books"))
                .andExpect(jsonPath("$.data[0].value").value(320.0));
    }
}
