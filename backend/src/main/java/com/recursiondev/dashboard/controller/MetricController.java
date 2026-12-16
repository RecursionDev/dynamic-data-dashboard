package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.MetricRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.service.MetricService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/metrics")
public class MetricController {

    private final MetricService metricService;

    public MetricController(MetricService metricService) {
        this.metricService = metricService;
    }

    @PostMapping
    public String generateMetric(@Valid @RequestBody MetricRequest request) {
        return metricService.generateMetric(request);
    }

    @GetMapping("/kpi")
    public ResponseEntity<ApiResponse<MetricResult>> getKpi(
            @RequestParam String datasetId,
            @RequestParam(defaultValue = "metricValue") String metricField,
            @RequestParam(defaultValue = "SUM") AggregationType aggregationType,
            Authentication authentication) {

        MetricResult result = metricService.computeKpi(
                datasetId, metricField, aggregationType, authentication.getName());

        return ResponseEntity.ok(ApiResponse.success("KPI computed successfully", result));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<Map<String, Double>>> getSummary(
            @RequestParam String datasetId,
            @RequestParam(defaultValue = "metricValue") String metricField,
            Authentication authentication) {

        Map<String, Double> summary = metricService.getSummaryMetrics(
                datasetId, metricField, authentication.getName());

        return ResponseEntity.ok(
                ApiResponse.success("Summary metrics computed successfully", summary));
    }

    @GetMapping("/chart")
    public ResponseEntity<ApiResponse<List<MetricResult>>> getChartData(
            @RequestParam String datasetId,
            @RequestParam String groupByField,
            @RequestParam(defaultValue = "metricValue") String metricField,
            @RequestParam(defaultValue = "SUM") AggregationType aggregationType,
            Authentication authentication) {

        List<MetricResult> results = metricService.computeChartData(
                datasetId, groupByField, metricField, aggregationType, authentication.getName());

        return ResponseEntity.ok(
                ApiResponse.success("Chart data computed successfully", results));
    }
}
