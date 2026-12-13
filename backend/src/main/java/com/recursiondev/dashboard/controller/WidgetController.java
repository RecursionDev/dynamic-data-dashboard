package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.WidgetRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.WidgetResponse;
import com.recursiondev.dashboard.service.WidgetConfigService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/widgets")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class WidgetController {

    private final WidgetConfigService widgetService;

    public WidgetController(
            WidgetConfigService widgetService) {

        this.widgetService = widgetService;
    }

    // 1. Create widget

    @PostMapping
    public ResponseEntity<ApiResponse<WidgetResponse>>
    createWidget(
            @Valid @RequestBody WidgetRequest request) {

        WidgetResponse response =
                widgetService.createWidget(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Widget created successfully",
                        response));
    }

    // 2. Get all widgets belonging to a dashboard

    @GetMapping("/dashboard/{dashboardId}")
    public ResponseEntity<ApiResponse<List<WidgetResponse>>>
    getWidgetsByDashboard(
            @PathVariable @Positive Long dashboardId) {

        List<WidgetResponse> responses =
                widgetService.getWidgetsByDashboardId(
                        dashboardId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Widgets retrieved successfully",
                        responses));
    }

    // 3. Get widget by ID

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<WidgetResponse>>
    getWidgetById(
            @PathVariable @Positive Long id) {

        WidgetResponse response =
                widgetService.getWidgetById(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Widget retrieved successfully",
                        response));
    }

    // 4. Update widget

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<WidgetResponse>>
    updateWidget(
            @PathVariable @Positive Long id,
            @Valid @RequestBody WidgetRequest request) {

        WidgetResponse response =
                widgetService.updateWidget(id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Widget updated successfully",
                        response));
    }

    // 5. Delete widget

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>>
    deleteWidget(
            @PathVariable @Positive Long id) {

        widgetService.deleteWidget(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Widget deleted successfully",
                        null));
    }
}