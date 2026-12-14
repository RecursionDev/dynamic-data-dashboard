package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.service.MetricService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Metrics", description = "KPI cards, workspace summary aggregations, chart data, and metric generation")
@SecurityRequirement(name = "bearerAuth")
public class MetricController {

    private final MetricService metricService;

    public MetricController(MetricService metricService) {
        this.metricService = metricService;
    }

    @PostMapping
    @Operation(summary = "Generate dynamic metrics for a workspace dataset")
    public ResponseEntity<ApiResponse<List<MetricResult>>> generateMetric(
            @Valid @RequestBody DashboardQueryRequest request
    ) {
        List<MetricResult> results = metricService.generateMetric(request);
        return ResponseEntity.ok(ApiResponse.success("Metrics generated successfully", results));
    }

    @GetMapping("/kpi")
    @Operation(summary = "Compute a single KPI metric for a workspace dataset")
    public ResponseEntity<ApiResponse<MetricResult>> getKpi(
            @RequestParam @Positive Long workspaceId,
            @RequestParam String datasetId,
            @RequestParam(defaultValue = "metricValue") String metricField,
            @RequestParam(defaultValue = "SUM") AggregationType aggregationType
    ) {
        MetricResult result = metricService.computeKpi(workspaceId, datasetId, metricField, aggregationType);
        return ResponseEntity.ok(ApiResponse.success("KPI computed successfully", result));
    }

    @GetMapping("/summary")
    @Operation(summary = "Compute summary aggregations (SUM, AVG, COUNT, MIN, MAX) for a workspace dataset")
    public ResponseEntity<ApiResponse<Map<String, Double>>> getSummary(
            @RequestParam @Positive Long workspaceId,
            @RequestParam String datasetId,
            @RequestParam(defaultValue = "metricValue") String metricField
    ) {
        Map<String, Double> summary = metricService.getSummaryMetrics(workspaceId, datasetId, metricField);
        return ResponseEntity.ok(ApiResponse.success("Summary metrics computed successfully", summary));
    }

    @GetMapping("/chart")
    @Operation(summary = "Compute grouped metric series for chart rendering")
    public ResponseEntity<ApiResponse<List<MetricResult>>> getChartData(
            @RequestParam @Positive Long workspaceId,
            @RequestParam String datasetId,
            @RequestParam String groupByField,
            @RequestParam(defaultValue = "metricValue") String metricField,
            @RequestParam(defaultValue = "SUM") AggregationType aggregationType
    ) {
        List<MetricResult> results = metricService.computeChartData(
                workspaceId, datasetId, groupByField, metricField, aggregationType
        );
        return ResponseEntity.ok(ApiResponse.success("Chart data computed successfully", results));
    }
}
