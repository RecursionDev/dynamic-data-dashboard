package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.WidgetRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.WidgetResponse;
import com.recursiondev.dashboard.service.WidgetConfigService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/widgets")
public class WidgetController {

    private final WidgetConfigService widgetService;

    public WidgetController(WidgetConfigService widgetService) {
        this.widgetService = widgetService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<WidgetResponse>> createWidget(
            @Valid @RequestBody WidgetRequest request,
            Authentication authentication) {
        WidgetResponse response = widgetService.createWidget(
                request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Widget created successfully", response));
    }

    @GetMapping("/dashboard/{dashboardId}")
    public ResponseEntity<ApiResponse<List<WidgetResponse>>> getWidgetsByDashboard(
            @PathVariable Long dashboardId,
            Authentication authentication) {
        List<WidgetResponse> responses = widgetService.getWidgetsByDashboardId(
                dashboardId, authentication.getName());
        return ResponseEntity.ok(
                ApiResponse.success("Widgets retrieved successfully", responses));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<WidgetResponse>> getWidgetById(
            @PathVariable Long id,
            Authentication authentication) {
        WidgetResponse response = widgetService.getWidgetById(
                id, authentication.getName());
        return ResponseEntity.ok(
                ApiResponse.success("Widget retrieved successfully", response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<WidgetResponse>> updateWidget(
            @PathVariable Long id,
            @Valid @RequestBody WidgetRequest request,
            Authentication authentication) {
        WidgetResponse response = widgetService.updateWidget(
                id, request, authentication.getName());
        return ResponseEntity.ok(
                ApiResponse.success("Widget updated successfully", response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteWidget(
            @PathVariable Long id,
            Authentication authentication) {
        widgetService.deleteWidget(id, authentication.getName());
        return ResponseEntity.ok(
                ApiResponse.success("Widget deleted successfully", null));
    }
}
