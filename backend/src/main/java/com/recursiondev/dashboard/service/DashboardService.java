
package com.recursiondev.dashboard.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.recursiondev.dashboard.dto.request.DashboardRequest;
import com.recursiondev.dashboard.dto.response.DashboardResponse;
import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.repository.DashboardRepository;

import jakarta.persistence.EntityNotFoundException;

@Service
public class DashboardService {

    private final DashboardRepository dashboardRepository;
    private final AccessService accessService;

    public DashboardService(
            DashboardRepository dashboardRepository,
            AccessService accessService) {

        this.dashboardRepository = dashboardRepository;
        this.accessService = accessService;
    }

    // 1. Create dashboard inside an authorized workspace
    public DashboardResponse createDashboard(
            DashboardRequest request,
            Long workspaceId,
            String email) {

        Workspace workspace =
                accessService.verifyWorkspaceAccess(workspaceId, email);

        Dashboard dashboard = new Dashboard();

        dashboard.setTitle(request.getTitle());
        dashboard.setDescription(request.getDescription());
        dashboard.setWorkspace(workspace);

        Dashboard savedDashboard =
                dashboardRepository.save(dashboard);

        return mapToResponse(savedDashboard);
    }

    // 2. Get all dashboards belonging to a workspace
    public List<DashboardResponse> getAllDashboards(
            Long workspaceId,
            String email) {

        accessService.verifyWorkspaceAccess(workspaceId, email);

        return dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_Email(
                        workspaceId, email)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // 3. Get dashboard by ID with ownership verification
    public DashboardResponse getDashboardById(
            Long id,
            String email) {

        Dashboard dashboard = dashboardRepository
                .findByIdAndWorkspace_Owner_Email(id, email)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Dashboard not found"));

        return mapToResponse(dashboard);
    }

    // 4. Update dashboard
    @Transactional
    public DashboardResponse updateDashboard(
            Long id,
            DashboardRequest request,
            String email) {

        Dashboard dashboard = dashboardRepository
                .findByIdAndWorkspace_Owner_Email(id, email)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Dashboard not found"));

        dashboard.setTitle(request.getTitle());
        dashboard.setDescription(request.getDescription());

        Dashboard updatedDashboard =
                dashboardRepository.save(dashboard);

        return mapToResponse(updatedDashboard);
    }

    // 5. Delete dashboard
    @Transactional
    public void deleteDashboard(Long id, String email) {

        Dashboard dashboard = dashboardRepository
                .findByIdAndWorkspace_Owner_Email(id, email)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Dashboard not found"));

        dashboardRepository.delete(dashboard);
    }

    // 6. Search dashboards by title
    public List<DashboardResponse> searchDashboard(
            Long workspaceId,
            String email,
            String title) {

        accessService.verifyWorkspaceAccess(workspaceId, email);

        return dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_EmailAndTitleContainingIgnoreCase(
                        workspaceId, email, title)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // 7. Get paginated dashboards
    public Page<DashboardResponse> getPagedDashboards(
            Long workspaceId,
            String email,
            Pageable pageable) {

        accessService.verifyWorkspaceAccess(workspaceId, email);

        return dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_Email(
                        workspaceId, email, pageable)
                .map(this::mapToResponse);
    }

    // 8. Get dashboards sorted by title
    public List<DashboardResponse> getSortedDashboards(
            Long workspaceId,
            String email) {

        accessService.verifyWorkspaceAccess(workspaceId, email);

        return dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_Email(
                        workspaceId,
                        email,
                        Sort.by(Sort.Direction.ASC, "title"))
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // 9. Convert Dashboard entity into DashboardResponse DTO
    private DashboardResponse mapToResponse(Dashboard dashboard) {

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
