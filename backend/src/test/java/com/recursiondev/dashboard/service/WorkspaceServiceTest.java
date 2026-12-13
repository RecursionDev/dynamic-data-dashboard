
package com.recursiondev.dashboard.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.entity.Dashboard;

import com.recursiondev.dashboard.repository.WorkspaceRepository;
import com.recursiondev.dashboard.repository.UserRepository;
import com.recursiondev.dashboard.repository.DashboardRepository;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceTest {

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DashboardRepository dashboardRepository;

    @InjectMocks
    private WorkspaceService workspaceService;

    private User owner;
    private Workspace workspace;

    @BeforeEach
    void setUp() {

        owner = new User();
        owner.setEmail("usera@test.com");

        workspace = new Workspace();
        workspace.setName("Test Workspace");
        workspace.setDescription("Testing workspace");
        workspace.setOwner(owner);
    }

    // Test workspace creation
    @Test
    void testCreateWorkspace() {

        when(userRepository.findByEmail("usera@test.com"))
                .thenReturn(Optional.of(owner));

        when(workspaceRepository.save(any(Workspace.class)))
                .thenReturn(workspace);

        Workspace result = workspaceService.createWorkspace(
                "Test Workspace",
                "Testing workspace",
                "usera@test.com");

        assertNotNull(result);
        assertEquals("Test Workspace", result.getName());
        assertEquals("usera@test.com", result.getOwner().getEmail());

        verify(workspaceRepository).save(any(Workspace.class));
    }

    // Test user not found during workspace creation
    @Test
    void testCreateWorkspaceUserNotFound() {

        when(userRepository.findByEmail("unknown@test.com"))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                workspaceService.createWorkspace(
                        "Test",
                        "Description",
                        "unknown@test.com"));

        verify(workspaceRepository, never()).save(any());
    }

    // Test getting all workspaces
    @Test
    void testGetAllWorkspaces() {

        when(workspaceRepository.findByOwnerEmail("usera@test.com"))
                .thenReturn(List.of(workspace));

        List<Workspace> result =
                workspaceService.getAllWorkspaces("usera@test.com");

        assertEquals(1, result.size());
        assertEquals("Test Workspace", result.get(0).getName());
    }

    // Test getting workspace by ID
    @Test
    void testGetWorkspaceById() {

        when(workspaceRepository.findByIdAndOwnerEmail(
                1L, "usera@test.com"))
                .thenReturn(Optional.of(workspace));

        Workspace result =
                workspaceService.getWorkspaceById(1L, "usera@test.com");

        assertNotNull(result);
        assertEquals("Test Workspace", result.getName());
        assertEquals("Testing workspace", result.getDescription());
    }

    // Test workspace not found
    @Test
    void testGetWorkspaceByIdNotFound() {

        when(workspaceRepository.findByIdAndOwnerEmail(
                99L, "userb@test.com"))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                workspaceService.getWorkspaceById(
                        99L, "userb@test.com"));
    }

    // Test updating workspace
    @Test
    void testUpdateWorkspace() {

        when(workspaceRepository.findByIdAndOwnerEmail(
                1L, "usera@test.com"))
                .thenReturn(Optional.of(workspace));

        when(workspaceRepository.save(workspace))
                .thenReturn(workspace);

        Workspace result = workspaceService.updateWorkspace(
                1L,
                "Updated Workspace",
                "Updated description",
                "usera@test.com");

        assertEquals("Updated Workspace", result.getName());
        assertEquals("Updated description", result.getDescription());
    }

    // Test updating workspace without authorization
    @Test
    void testUpdateWorkspaceAccessDenied() {

        when(workspaceRepository.findByIdAndOwnerEmail(
                1L, "userb@test.com"))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                workspaceService.updateWorkspace(
                        1L,
                        "Hacked",
                        "Attempt",
                        "userb@test.com"));

        verify(workspaceRepository, never()).save(any());
    }

    // Test deleting workspace successfully
    @Test
    void testDeleteWorkspaceSuccessfully() {

        when(workspaceRepository.findByIdAndOwnerEmail(
                1L, "usera@test.com"))
                .thenReturn(Optional.of(workspace));

        when(dashboardRepository.findByWorkspace_IdAndWorkspace_Owner_Email(
                1L, "usera@test.com"))
                .thenReturn(List.of());

        assertDoesNotThrow(() ->
                workspaceService.deleteWorkspace(
                        1L, "usera@test.com"));

        verify(workspaceRepository).delete(workspace);
    }

    // Test preventing deletion when dashboards exist
    @Test
    void testDeleteWorkspaceWithDashboards() {

        when(workspaceRepository.findByIdAndOwnerEmail(
                1L, "usera@test.com"))
                .thenReturn(Optional.of(workspace));

        when(dashboardRepository.findByWorkspace_IdAndWorkspace_Owner_Email(
                1L, "usera@test.com"))
                .thenReturn(List.of(new Dashboard()));

        assertThrows(IllegalStateException.class, () ->
                workspaceService.deleteWorkspace(
                        1L, "usera@test.com"));

        verify(workspaceRepository, never()).delete(any());
    }

    // Test deleting workspace without authorization
    @Test
    void testDeleteWorkspaceAccessDenied() {

        when(workspaceRepository.findByIdAndOwnerEmail(
                1L, "userb@test.com"))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                workspaceService.deleteWorkspace(
                        1L, "userb@test.com"));

        verify(workspaceRepository, never()).delete(any());
    }
}
