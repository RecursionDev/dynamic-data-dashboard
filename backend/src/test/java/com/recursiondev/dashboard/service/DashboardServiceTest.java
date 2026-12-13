
package com.recursiondev.dashboard.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import com.recursiondev.dashboard.dto.request.DashboardRequest;
import com.recursiondev.dashboard.dto.response.DashboardResponse;
import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.repository.DashboardRepository;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private DashboardRepository dashboardRepository;

    @Mock
    private AccessService accessService;

    @InjectMocks
    private DashboardService dashboardService;

    private Workspace workspace;
    private Dashboard dashboard;
    private DashboardRequest request;

    private final String email = "usera@test.com";

    @BeforeEach
    void setUp() {

        workspace = new Workspace();

        ReflectionTestUtils.setField(workspace, "id", 1L);

        workspace.setName("Development");
        workspace.setDescription("Development workspace");

        dashboard = new Dashboard();
        dashboard.setTitle("Sales Dashboard");
        dashboard.setDescription("Sales performance");

        dashboard.setWorkspace(workspace);

        request = new DashboardRequest();
        request.setTitle("Sales Dashboard");
        request.setDescription("Sales performance");
    }

    // 1. Test dashboard creation inside a workspace
    @Test
    void testCreateDashboard() {

        when(accessService.verifyWorkspaceAccess(1L, email))
                .thenReturn(workspace);

        when(dashboardRepository.save(any(Dashboard.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DashboardResponse result =
                dashboardService.createDashboard(request, 1L, email);

        assertNotNull(result);
        assertEquals("Sales Dashboard", result.getTitle());
        assertEquals("Sales performance", result.getDescription());
        assertEquals(1L, result.getWorkspaceId());

        verify(accessService).verifyWorkspaceAccess(1L, email);
        verify(dashboardRepository).save(any(Dashboard.class));
    }

    // 2. Test getting all dashboards in a workspace
    @Test
    void testGetAllDashboards() {

        when(accessService.verifyWorkspaceAccess(1L, email))
                .thenReturn(workspace);

        when(dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_Email(1L, email))
                .thenReturn(List.of(dashboard));

        List<DashboardResponse> result =
                dashboardService.getAllDashboards(1L, email);

        assertEquals(1, result.size());
        assertEquals("Sales Dashboard", result.get(0).getTitle());
        assertEquals(1L, result.get(0).getWorkspaceId());

        verify(accessService).verifyWorkspaceAccess(1L, email);
    }

    // 3. Test getting dashboard by ID
    @Test
    void testGetDashboardById() {

        when(dashboardRepository
                .findByIdAndWorkspace_Owner_Email(10L, email))
                .thenReturn(Optional.of(dashboard));

        DashboardResponse result =
                dashboardService.getDashboardById(10L, email);

        assertNotNull(result);
        assertEquals("Sales Dashboard", result.getTitle());
        assertEquals(1L, result.getWorkspaceId());
    }

    // 4. Test dashboard not found or access denied
    @Test
    void testGetDashboardByIdNotFound() {

        when(dashboardRepository
                .findByIdAndWorkspace_Owner_Email(99L, email))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                dashboardService.getDashboardById(99L, email));
    }

    // 5. Test updating dashboard
    @Test
    void testUpdateDashboard() {

        DashboardRequest updateRequest = new DashboardRequest();
        updateRequest.setTitle("Updated Dashboard");
        updateRequest.setDescription("Updated description");

        when(dashboardRepository
                .findByIdAndWorkspace_Owner_Email(10L, email))
                .thenReturn(Optional.of(dashboard));

        when(dashboardRepository.save(any(Dashboard.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DashboardResponse result =
                dashboardService.updateDashboard(
                        10L, updateRequest, email);

        assertEquals("Updated Dashboard", result.getTitle());
        assertEquals("Updated description", result.getDescription());
        assertEquals(1L, result.getWorkspaceId());

        verify(dashboardRepository).save(dashboard);
    }

    // 6. Test updating dashboard without authorization
    @Test
    void testUpdateDashboardAccessDenied() {

        when(dashboardRepository
                .findByIdAndWorkspace_Owner_Email(10L, "userb@test.com"))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                dashboardService.updateDashboard(
                        10L, request, "userb@test.com"));

        verify(dashboardRepository, never()).save(any());
    }

    // 7. Test deleting dashboard
    @Test
    void testDeleteDashboard() {

        when(dashboardRepository
                .findByIdAndWorkspace_Owner_Email(10L, email))
                .thenReturn(Optional.of(dashboard));

        assertDoesNotThrow(() ->
                dashboardService.deleteDashboard(10L, email));

        verify(dashboardRepository).delete(dashboard);
    }

    // 8. Test searching dashboards by title
    @Test
    void testSearchDashboard() {

        when(accessService.verifyWorkspaceAccess(1L, email))
                .thenReturn(workspace);

        when(dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_EmailAndTitleContainingIgnoreCase(
                        1L, email, "Sales"))
                .thenReturn(List.of(dashboard));

        List<DashboardResponse> result =
                dashboardService.searchDashboard(1L, email, "Sales");

        assertEquals(1, result.size());
        assertEquals("Sales Dashboard", result.get(0).getTitle());
        assertEquals(1L, result.get(0).getWorkspaceId());
    }

    // 9. Test paginated dashboards
    @Test
    void testGetPagedDashboards() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<Dashboard> dashboardPage =
                new PageImpl<>(List.of(dashboard));

        when(accessService.verifyWorkspaceAccess(1L, email))
                .thenReturn(workspace);

        when(dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_Email(
                        1L, email, pageable))
                .thenReturn(dashboardPage);

        Page<DashboardResponse> result =
                dashboardService.getPagedDashboards(
                        1L, email, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("Sales Dashboard",
                result.getContent().get(0).getTitle());
        assertEquals(1L,
                result.getContent().get(0).getWorkspaceId());
    }

    // 10. Test sorting dashboards by title
    @Test
    void testGetSortedDashboards() {

        when(accessService.verifyWorkspaceAccess(1L, email))
                .thenReturn(workspace);

        when(dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_Email(
                        eq(1L), eq(email), any(Sort.class)))
                .thenReturn(List.of(dashboard));

        List<DashboardResponse> result =
                dashboardService.getSortedDashboards(1L, email);

        assertEquals(1, result.size());
        assertEquals("Sales Dashboard", result.get(0).getTitle());
    }
}
