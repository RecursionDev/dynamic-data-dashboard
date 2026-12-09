
package com.recursiondev.dashboard.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.repository.WorkspaceRepository;
import com.recursiondev.dashboard.repository.UserRepository;
import com.recursiondev.dashboard.repository.DashboardRepository;

import jakarta.persistence.EntityNotFoundException;

@Service
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;
    private final DashboardRepository dashboardRepository;

    public WorkspaceService(
            WorkspaceRepository workspaceRepository,
            UserRepository userRepository,
            DashboardRepository dashboardRepository) {

        this.workspaceRepository = workspaceRepository;
        this.userRepository = userRepository;
        this.dashboardRepository = dashboardRepository;
    }

    // 1. Create workspace
    public Workspace createWorkspace(
            String name,
            String description,
            String email) {

        User owner = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new EntityNotFoundException("User not found"));

        Workspace workspace = new Workspace();
        workspace.setName(name);
        workspace.setDescription(description);
        workspace.setOwner(owner);

        return workspaceRepository.save(workspace);
    }

    // 2. Get all workspaces belonging to a user
    public List<Workspace> getAllWorkspaces(String email) {

        return workspaceRepository.findByOwnerEmail(email);
    }

    // 3. Get workspace by ID
    public Workspace getWorkspaceById(Long id, String email) {

        return workspaceRepository.findByIdAndOwnerEmail(id, email)
                .orElseThrow(() ->
                        new EntityNotFoundException("Workspace not found"));
    }

    // 4. Update workspace
    public Workspace updateWorkspace(
            Long id,
            String name,
            String description,
            String email) {

        Workspace workspace = workspaceRepository
                .findByIdAndOwnerEmail(id, email)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Workspace not found or access denied"));

        workspace.setName(name);
        workspace.setDescription(description);

        return workspaceRepository.save(workspace);
    }

    // 5. Delete workspace
    @Transactional
    public void deleteWorkspace(Long id, String email) {

        Workspace workspace = workspaceRepository
                .findByIdAndOwnerEmail(id, email)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Workspace not found or access denied"));

        // Check whether the workspace contains dashboards
        boolean hasDashboards = !dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_Email(
                        id, email)
                .isEmpty();

        if (hasDashboards) {
            throw new IllegalStateException(
                    "Cannot delete workspace because it contains dashboards");
        }

        workspaceRepository.delete(workspace);
    }
}
