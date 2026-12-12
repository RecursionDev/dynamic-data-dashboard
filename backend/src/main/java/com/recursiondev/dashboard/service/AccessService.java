package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.repository.WorkspaceRepository;
import com.recursiondev.dashboard.repository.DashboardRepository;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AccessService {

    private final WorkspaceRepository workspaceRepository;
    private final DashboardRepository dashboardRepository;

    public AccessService(
            WorkspaceRepository workspaceRepository,
            DashboardRepository dashboardRepository) {

        this.workspaceRepository = workspaceRepository;
        this.dashboardRepository = dashboardRepository;
    }

    public String getCurrentUserEmail() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {

            throw new AccessDeniedException(
                    "Authentication required");
        }

        return authentication.getName();
    }

    public Workspace verifyWorkspaceAccess(
            Long workspaceId, String email) {

        return workspaceRepository
                .findByIdAndOwnerEmail(workspaceId, email)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Workspace not found or access denied"));
    }

    public Workspace verifyWorkspaceAccess(Long workspaceId) {

        return verifyWorkspaceAccess(
                workspaceId,
                getCurrentUserEmail()
        );
    }

    public Dashboard verifyDashboardAccess(Long dashboardId) {

        Dashboard dashboard = dashboardRepository
                .findById(dashboardId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Dashboard not found"));

        verifyWorkspaceAccess(
                dashboard.getWorkspace().getId()
        );

        return dashboard;
    }
}