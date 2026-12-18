package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.service.SavedMetricService;
import com.recursiondev.dashboard.service.SavedMetricService.MetricRequest;
import com.recursiondev.dashboard.service.SavedMetricService.MetricResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/workspaces/{workspaceId}/saved-metrics")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class SavedMetricController {

    private final SavedMetricService service;

    public SavedMetricController(
            SavedMetricService service
    ) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MetricResponse create(
            @PathVariable @Positive Long workspaceId,
            @Valid @RequestBody MetricRequest request
    ) {
        return service.create(workspaceId, request);
    }

    @GetMapping
    public List<MetricResponse> list(
            @PathVariable @Positive Long workspaceId
    ) {
        return service.list(workspaceId);
    }

    @PutMapping("/{id}")
    public MetricResponse update(
            @PathVariable @Positive Long workspaceId,
            @PathVariable String id,
            @Valid @RequestBody MetricRequest request
    ) {
        return service.update(workspaceId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable @Positive Long workspaceId,
            @PathVariable String id
    ) {
        service.delete(workspaceId, id);
    }
}