
package com.recursiondev.dashboard.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.recursiondev.dashboard.dto.request.DashboardRequest;
import com.recursiondev.dashboard.dto.response.DashboardResponse;
import com.recursiondev.dashboard.service.DashboardService;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/dashboards")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // 1. Create dashboard
    @Operation(summary = "Create a new dashboard")
    @PostMapping("/workspace/{workspaceId}")
    public DashboardResponse createDashboard(
            @PathVariable Long workspaceId,
            @Valid @RequestBody DashboardRequest request,
            Authentication authentication) {

        return dashboardService.createDashboard(
                request,
                workspaceId,
                authentication.getName()
        );
    }

    // 2. Get all dashboards in a workspace
    @Operation(summary = "Get all dashboards in a workspace")
    @GetMapping("/workspace/{workspaceId}")
    public List<DashboardResponse> getAllDashboards(
            @PathVariable Long workspaceId,
            Authentication authentication) {

        return dashboardService.getAllDashboards(
                workspaceId,
                authentication.getName()
        );
    }

    // 3. Get dashboard by ID
    @Operation(summary = "Get dashboard by ID")
    @GetMapping("/{id}")
    public DashboardResponse getDashboardById(
            @PathVariable Long id,
            Authentication authentication) {

        return dashboardService.getDashboardById(
                id,
                authentication.getName()
        );
    }

    // 4. Update dashboard
    @Operation(summary = "Update dashboard by ID")
    @PutMapping("/{id}")
    public DashboardResponse updateDashboard(
            @PathVariable Long id,
            @Valid @RequestBody DashboardRequest request,
            Authentication authentication) {

        return dashboardService.updateDashboard(
                id,
                request,
                authentication.getName()
        );
    }

    // 5. Delete dashboard
    @Operation(summary = "Delete dashboard by ID")
    @DeleteMapping("/{id}")
    public void deleteDashboard(
            @PathVariable Long id,
            Authentication authentication) {

        dashboardService.deleteDashboard(
                id,
                authentication.getName()
        );
    }

    // 6. Search dashboards by title
    @Operation(summary = "Search dashboards by title")
    @GetMapping("/workspace/{workspaceId}/search")
    public List<DashboardResponse> searchDashboards(
            @PathVariable Long workspaceId,
            @RequestParam String title,
            Authentication authentication) {

        return dashboardService.searchDashboard(
                workspaceId,
                authentication.getName(),
                title
        );
    }

    // 7. Get paginated dashboards
    @Operation(summary = "Get paginated dashboards")
    @GetMapping("/workspace/{workspaceId}/paged")
    public Page<DashboardResponse> getPagedDashboards(
            @PathVariable Long workspaceId,
            Pageable pageable,
            Authentication authentication) {

        return dashboardService.getPagedDashboards(
                workspaceId,
                authentication.getName(),
                pageable
        );
    }

    // 8. Get dashboards sorted by title
    @Operation(summary = "Get dashboards sorted by title")
    @GetMapping("/workspace/{workspaceId}/sorted")
    public List<DashboardResponse> getSortedDashboards(
            @PathVariable Long workspaceId,
            Authentication authentication) {

        return dashboardService.getSortedDashboards(
                workspaceId,
                authentication.getName()
        );
    }
}
