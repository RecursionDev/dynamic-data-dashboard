package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.MetricRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.service.MetricService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/metrics")
@Tag(name = "Metrics", description = "KPI cards, dataset summary aggregations, chart data, and metric generation")
public class MetricController {

    private final MetricService metricService;

    public MetricController(MetricService metricService) {
        this.metricService = metricService;
    }

    @PostMapping
    @Operation(summary = "Generate grouped aggregation metrics from a dataset")
    public ResponseEntity<ApiResponse<List<MetricResult>>> generateMetric(
            @Valid @RequestBody MetricRequest request
    ) {
        List<MetricResult> results = metricService.generateMetricResults(request);
        return ResponseEntity.ok(ApiResponse.success("Metrics generated successfully", results));
    }

    @GetMapping("/kpi")
    @Operation(summary = "Compute a single KPI metric for a dataset")
    public ResponseEntity<ApiResponse<MetricResult>> getKpi(
            @RequestParam String datasetId,
            @RequestParam(defaultValue = "metricValue") String metricField,
            @RequestParam(defaultValue = "SUM") AggregationType aggregationType
    ) {
        MetricResult result = metricService.computeKpi(datasetId, metricField, aggregationType);
        return ResponseEntity.ok(ApiResponse.success("KPI computed successfully", result));
    }

    @GetMapping("/summary")
    @Operation(summary = "Compute all summary aggregations (SUM, AVG, COUNT, MIN, MAX) for a dataset")
    public ResponseEntity<ApiResponse<Map<String, Double>>> getSummary(
            @RequestParam String datasetId,
            @RequestParam(defaultValue = "metricValue") String metricField
    ) {
        Map<String, Double> summary = metricService.getSummaryMetrics(datasetId, metricField);
        return ResponseEntity.ok(ApiResponse.success("Summary metrics computed successfully", summary));
    }

    @GetMapping("/chart")
    @Operation(summary = "Compute grouped metric values ready for chart rendering")
    public ResponseEntity<ApiResponse<List<MetricResult>>> getChartData(
            @RequestParam String datasetId,
            @RequestParam String groupByField,
            @RequestParam(defaultValue = "metricValue") String metricField,
            @RequestParam(defaultValue = "SUM") AggregationType aggregationType
    ) {
        List<MetricResult> results = metricService.computeChartData(datasetId, groupByField, metricField, aggregationType);
        return ResponseEntity.ok(ApiResponse.success("Chart data computed successfully", results));
    }
}
