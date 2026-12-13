
package com.recursiondev.dashboard.controller;

import java.util.List;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.service.WorkspaceService;
import com.recursiondev.dashboard.dto.request.WorkspaceRequest;
import com.recursiondev.dashboard.dto.response.WorkspaceResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    public WorkspaceController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @PostMapping
    public WorkspaceResponse createWorkspace(
            @Valid @RequestBody WorkspaceRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        Workspace workspace = workspaceService.createWorkspace(
                request.getName(),
                request.getDescription(),
                email);

        return toResponse(workspace);
    }

    @GetMapping
    public List<WorkspaceResponse> getAllWorkspaces(
            Authentication authentication) {

        String email = authentication.getName();

        return workspaceService.getAllWorkspaces(email)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public WorkspaceResponse getWorkspaceById(
            @PathVariable Long id,
            Authentication authentication) {

        String email = authentication.getName();

        Workspace workspace =
                workspaceService.getWorkspaceById(id, email);

        return toResponse(workspace);
    }

    @PutMapping("/{id}")
    public WorkspaceResponse updateWorkspace(
            @PathVariable Long id,
            @Valid @RequestBody WorkspaceRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        Workspace workspace = workspaceService.updateWorkspace(
                id,
                request.getName(),
                request.getDescription(),
                email);

        return toResponse(workspace);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWorkspace(
            @PathVariable Long id, Authentication authentication) {

        String email = authentication.getName();
        workspaceService.deleteWorkspace(id, email);

        return ResponseEntity.noContent().build();
    }

    private WorkspaceResponse toResponse(Workspace workspace) {
        return new WorkspaceResponse(
                workspace.getId(),
                workspace.getName(),
                workspace.getDescription(),
                workspace.getCreatedAt());
    }
}
