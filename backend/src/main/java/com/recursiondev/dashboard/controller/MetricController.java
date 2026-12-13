package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.service.MetricService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Validated
@RequestMapping("/api/metrics")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class MetricController {

    private final MetricService metricService;

    public MetricController(
            MetricService metricService) {

        this.metricService = metricService;
    }

    // Generate dynamic metric

    @PostMapping
    public ResponseEntity<ApiResponse<List<MetricResult>>>
    generateMetric(
            @Valid @RequestBody DashboardQueryRequest request) {

        List<MetricResult> results =
                metricService.generateMetric(request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Metrics generated successfully",
                        results
                )
        );
    }

    // Get KPI

    @GetMapping("/kpi")
    public ResponseEntity<ApiResponse<MetricResult>>
    getKpi(

            @RequestParam @Positive Long workspaceId,

            @RequestParam String datasetId,

            @RequestParam(defaultValue = "metricValue")
            String metricField,

            @RequestParam(defaultValue = "SUM")
            AggregationType aggregationType) {

        MetricResult result =
                metricService.computeKpi(
                        workspaceId,
                        datasetId,
                        metricField,
                        aggregationType
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "KPI computed successfully",
                        result
                )
        );
    }

    // Get summary

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<Map<String, Double>>>
    getSummary(

            @RequestParam @Positive Long workspaceId,

            @RequestParam String datasetId,

            @RequestParam(defaultValue = "metricValue")
            String metricField) {

        Map<String, Double> summary =
                metricService.getSummaryMetrics(
                        workspaceId,
                        datasetId,
                        metricField
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Summary metrics computed successfully",
                        summary
                )
        );
    }

    // Get chart data

    @GetMapping("/chart")
    public ResponseEntity<ApiResponse<List<MetricResult>>>
    getChartData(

            @RequestParam @Positive Long workspaceId,

            @RequestParam String datasetId,

            @RequestParam String groupByField,

            @RequestParam(defaultValue = "metricValue")
            String metricField,

            @RequestParam(defaultValue = "SUM")
            AggregationType aggregationType) {

        List<MetricResult> results =
                metricService.computeChartData(
                        workspaceId,
                        datasetId,
                        groupByField,
                        metricField,
                        aggregationType
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Chart data computed successfully",
                        results
                )
        );
    }
}