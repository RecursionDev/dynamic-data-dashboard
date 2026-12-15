package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.WidgetRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.dto.response.WidgetResponse;
import com.recursiondev.dashboard.service.WidgetConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Validated
@RequestMapping("/api/widgets")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
@Tag(name = "Widgets", description = "Ownership-enforced widget CRUD and live data execution endpoints")
@SecurityRequirement(name = "bearerAuth")
public class WidgetController {

    private final WidgetConfigService widgetService;

    public WidgetController(WidgetConfigService widgetService) {
        this.widgetService = widgetService;
    }

    @PostMapping
    @Operation(summary = "Create and attach a widget configuration to a dashboard")
    public ResponseEntity<ApiResponse<WidgetResponse>> createWidget(
            @Valid @RequestBody WidgetRequest request
    ) {
        WidgetResponse response = widgetService.createWidget(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Widget created successfully", response));
    }

    @GetMapping("/dashboard/{dashboardId}")
    @Operation(summary = "List all widgets belonging to an authorized dashboard")
    public ResponseEntity<ApiResponse<List<WidgetResponse>>> getWidgetsByDashboard(
            @PathVariable @Positive Long dashboardId
    ) {
        List<WidgetResponse> responses = widgetService.getWidgetsByDashboardId(dashboardId);
        return ResponseEntity.ok(ApiResponse.success("Widgets retrieved successfully", responses));
    }

    @GetMapping("/dashboard/{dashboardId}/data")
    @Operation(summary = "Batch execute queries for all widgets on an authorized dashboard")
    public ResponseEntity<ApiResponse<Map<Long, List<MetricResult>>>> getDashboardWidgetsData(
            @PathVariable @Positive Long dashboardId
    ) {
        Map<Long, List<MetricResult>> data = widgetService.getDashboardWidgetsData(dashboardId);
        return ResponseEntity.ok(ApiResponse.success("Dashboard widgets data retrieved successfully", data));
    }

    @GetMapping("/dashboard/{dashboardId}/count")
    @Operation(summary = "Count widgets configured on an authorized dashboard")
    public ResponseEntity<ApiResponse<Long>> countWidgetsByDashboard(
            @PathVariable @Positive Long dashboardId
    ) {
        long count = widgetService.countWidgetsByDashboard(dashboardId);
        return ResponseEntity.ok(ApiResponse.success("Widget count retrieved successfully", count));
    }

    @DeleteMapping("/dashboard/{dashboardId}")
    @Operation(summary = "Delete all widgets belonging to an authorized dashboard")
    public ResponseEntity<ApiResponse<Void>> deleteWidgetsByDashboard(
            @PathVariable @Positive Long dashboardId
    ) {
        widgetService.deleteWidgetsByDashboard(dashboardId);
        return ResponseEntity.ok(ApiResponse.success("Dashboard widgets deleted successfully", null));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a widget configuration by ID")
    public ResponseEntity<ApiResponse<WidgetResponse>> getWidgetById(
            @PathVariable @Positive Long id
    ) {
        WidgetResponse response = widgetService.getWidgetById(id);
        return ResponseEntity.ok(ApiResponse.success("Widget retrieved successfully", response));
    }

    @GetMapping("/{id}/data")
    @Operation(summary = "Execute a saved widget's dataset query and return aggregated data points")
    public ResponseEntity<ApiResponse<List<MetricResult>>> getWidgetData(
            @PathVariable @Positive Long id
    ) {
        List<MetricResult> data = widgetService.getWidgetData(id);
        return ResponseEntity.ok(ApiResponse.success("Widget data retrieved successfully", data));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a widget configuration")
    public ResponseEntity<ApiResponse<WidgetResponse>> updateWidget(
            @PathVariable @Positive Long id,
            @Valid @RequestBody WidgetRequest request
    ) {
        WidgetResponse response = widgetService.updateWidget(id, request);
        return ResponseEntity.ok(ApiResponse.success("Widget updated successfully", response));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a widget configuration")
    public ResponseEntity<ApiResponse<Void>> deleteWidget(
            @PathVariable @Positive Long id
    ) {
        widgetService.deleteWidget(id);
        return ResponseEntity.ok(ApiResponse.success("Widget deleted successfully", null));
    }
}
