
package com.recursiondev.dashboard.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.dto.response.DashboardResponse;
import com.recursiondev.dashboard.service.DashboardService;

@RestController
@RequestMapping("/api/dashboards")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @PostMapping("/workspace/{workspaceId}")
    public DashboardResponse createDashboard(
            @PathVariable Long workspaceId,
            @RequestBody Dashboard dashboard,
            Authentication authentication) {

        Dashboard savedDashboard = dashboardService.createDashboard(
                dashboard,
                workspaceId,
                authentication.getName());

        return toResponse(savedDashboard);
    }

    @GetMapping("/workspace/{workspaceId}")
    public List<DashboardResponse> getAllDashboards(
            @PathVariable Long workspaceId,
            Authentication authentication) {

        return dashboardService.getAllDashboards(
                workspaceId,
                authentication.getName())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public DashboardResponse getDashboardById(
            @PathVariable Long id,
            Authentication authentication) {

        Dashboard dashboard = dashboardService.getDashboardById(
                id,
                authentication.getName());

        return toResponse(dashboard);
    }

    @PutMapping("/{id}")
    public DashboardResponse updateDashboard(
            @PathVariable Long id,
            @RequestBody Dashboard dashboard,
            Authentication authentication) {

        Dashboard updatedDashboard = dashboardService.updateDashboard(
                id,
                dashboard,
                authentication.getName());

        return toResponse(updatedDashboard);
    }

    @DeleteMapping("/{id}")
    public void deleteDashboard(
            @PathVariable Long id,
            Authentication authentication) {

        dashboardService.deleteDashboard(
                id,
                authentication.getName());
    }

    private DashboardResponse toResponse(Dashboard dashboard) {

        DashboardResponse response = new DashboardResponse();

        response.setId(dashboard.getId());
        response.setTitle(dashboard.getTitle());
        response.setDescription(dashboard.getDescription());
        response.setCreatedAt(dashboard.getCreatedAt());
        response.setUpdatedAt(dashboard.getUpdatedAt());
        response.setWorkspaceId(dashboard.getWorkspace().getId());

        return response;
    }
}
