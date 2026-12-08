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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/widgets")
@Tag(name = "Widgets", description = "Widget configuration CRUD and live data execution endpoints")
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
    @Operation(summary = "List all widgets belonging to a dashboard")
    public ResponseEntity<ApiResponse<List<WidgetResponse>>> getWidgetsByDashboard(
            @PathVariable Long dashboardId
    ) {
        List<WidgetResponse> responses = widgetService.getWidgetsByDashboardId(dashboardId);
        return ResponseEntity.ok(ApiResponse.success("Widgets retrieved successfully", responses));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a widget configuration by ID")
    public ResponseEntity<ApiResponse<WidgetResponse>> getWidgetById(
            @PathVariable Long id
    ) {
        WidgetResponse response = widgetService.getWidgetById(id);
        return ResponseEntity.ok(ApiResponse.success("Widget retrieved successfully", response));
    }

    @GetMapping("/{id}/data")
    @Operation(summary = "Execute a saved widget's dataset query and return aggregated data points")
    public ResponseEntity<ApiResponse<List<MetricResult>>> getWidgetData(
            @PathVariable Long id
    ) {
        List<MetricResult> data = widgetService.getWidgetData(id);
        return ResponseEntity.ok(ApiResponse.success("Widget data retrieved successfully", data));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a widget configuration")
    public ResponseEntity<ApiResponse<WidgetResponse>> updateWidget(
            @PathVariable Long id,
            @Valid @RequestBody WidgetRequest request
    ) {
        WidgetResponse response = widgetService.updateWidget(id, request);
        return ResponseEntity.ok(ApiResponse.success("Widget updated successfully", response));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a widget configuration")
    public ResponseEntity<ApiResponse<Void>> deleteWidget(
            @PathVariable Long id
    ) {
        widgetService.deleteWidget(id);
        return ResponseEntity.ok(ApiResponse.success("Widget deleted successfully", null));
    }
}
