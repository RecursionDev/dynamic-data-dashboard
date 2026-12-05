package com.recursiondev.dashboard.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.recursiondev.dashboard.dto.request.DashboardRequest;
import com.recursiondev.dashboard.dto.response.DashboardResponse;
import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.service.DashboardService;

import jakarta.validation.Valid;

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
            @Valid @RequestBody DashboardRequest request,
            Authentication authentication) {

        Dashboard dashboard = new Dashboard();
        dashboard.setTitle(request.getTitle());
        dashboard.setDescription(request.getDescription());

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

        return dashboardService
                .getAllDashboards(workspaceId, authentication.getName())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public DashboardResponse getDashboardById(
            @PathVariable Long id,
            Authentication authentication) {

        return toResponse(dashboardService.getDashboardById(
                id, authentication.getName()));
    }

    @PutMapping("/{id}")
    public DashboardResponse updateDashboard(
            @PathVariable Long id,
            @Valid @RequestBody DashboardRequest request,
            Authentication authentication) {

        Dashboard updatedDashboard = new Dashboard();
        updatedDashboard.setTitle(request.getTitle());
        updatedDashboard.setDescription(request.getDescription());

        return toResponse(dashboardService.updateDashboard(
                id,
                updatedDashboard,
                authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public void deleteDashboard(
            @PathVariable Long id,
            Authentication authentication) {

        dashboardService.deleteDashboard(id, authentication.getName());
    }

    @GetMapping("/search")
    public List<DashboardResponse> searchDashboards(
            @RequestParam String title,
            Authentication authentication) {

        return dashboardService.searchDashboard(
                title, authentication.getName())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/paged")
    public Page<DashboardResponse> getPagedDashboards(
            Pageable pageable,
            Authentication authentication) {

        return dashboardService
                .getPagedDashboards(pageable, authentication.getName())
                .map(this::toResponse);
    }

    @GetMapping("/sorted")
    public List<DashboardResponse> getSortedDashboards(
            Authentication authentication) {

        return dashboardService.getSortedDashboards(
                authentication.getName())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private DashboardResponse toResponse(Dashboard dashboard) {

        DashboardResponse response = new DashboardResponse();

        response.setId(dashboard.getId());
        response.setTitle(dashboard.getTitle());
        response.setDescription(dashboard.getDescription());
        response.setCreatedAt(dashboard.getCreatedAt());
        response.setUpdatedAt(dashboard.getUpdatedAt());

        if (dashboard.getWorkspace() != null) {
            response.setWorkspaceId(dashboard.getWorkspace().getId());
        }

        return response;
    }
}
