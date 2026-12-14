package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.service.DashboardQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboards/query")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
@Tag(name = "Dashboard Queries", description = "Dynamic Criteria aggregation queries and allowed schema metadata")
@SecurityRequirement(name = "bearerAuth")
public class DashboardQueryController {

    private final DashboardQueryService queryService;

    public DashboardQueryController(DashboardQueryService queryService) {
        this.queryService = queryService;
    }

    @PostMapping
    @Operation(summary = "Execute a dynamic workspace-scoped aggregation query on a dataset")
    public ResponseEntity<List<MetricResult>> executeQuery(
            @Valid @RequestBody DashboardQueryRequest request
    ) {
        List<MetricResult> results = queryService.executeQuery(request);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/allowed-fields")
    @Operation(summary = "Retrieve allowed groupBy, metric, filter fields, and aggregation types")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAllowedFields() {
        Map<String, Object> schema = queryService.getAllowedFields();
        return ResponseEntity.ok(ApiResponse.success("Allowed fields retrieved successfully", schema));
    }
}
