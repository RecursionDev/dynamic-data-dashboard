
package com.recursiondev.dashboard.service;

import java.util.List;

import org.springframework.stereotype.Service;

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

    public List<Workspace> getAllWorkspaces(String email) {
        return workspaceRepository.findByOwnerEmail(email);
    }

    public Workspace getWorkspaceById(Long id, String email) {
        return workspaceRepository.findByIdAndOwnerEmail(id, email)
                .orElseThrow(() ->
                        new EntityNotFoundException("Workspace not found"));
    }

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
    
    public void deleteWorkspace(Long id, String email) {

        Workspace workspace = workspaceRepository
                .findByIdAndOwnerEmail(id, email)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Workspace not found or access denied"));

        boolean hasDashboards = !dashboardRepository
                .findByWorkspaceIdAndWorkspaceOwnerEmail(id, email)
                .isEmpty();

        if (hasDashboards) {
            throw new IllegalStateException(
                    "Cannot delete workspace because it contains dashboards");
        }

        workspaceRepository.delete(workspace);
    }
}
