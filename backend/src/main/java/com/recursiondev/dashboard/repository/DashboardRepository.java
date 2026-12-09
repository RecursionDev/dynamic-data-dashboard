
package com.recursiondev.dashboard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import com.recursiondev.dashboard.entity.Dashboard;

public interface DashboardRepository
        extends JpaRepository<Dashboard, Long> {

    // Find all dashboards belonging to a workspace and its owner
    List<Dashboard> findByWorkspace_IdAndWorkspace_Owner_Email(
            Long workspaceId,
            String email
    );

    // Find dashboard by ID and verify workspace ownership
    Optional<Dashboard> findByIdAndWorkspace_Owner_Email(
            Long id,
            String email
    );

    // Search dashboards by title within a workspace
    List<Dashboard> findByWorkspace_IdAndWorkspace_Owner_EmailAndTitleContainingIgnoreCase(
            Long workspaceId,
            String email,
            String title
    );

    // Get paginated dashboards within a workspace
    Page<Dashboard> findByWorkspace_IdAndWorkspace_Owner_Email(
            Long workspaceId,
            String email,
            Pageable pageable
    );

    // Get sorted dashboards within a workspace
    List<Dashboard> findByWorkspace_IdAndWorkspace_Owner_Email(
            Long workspaceId,
            String email,
            Sort sort
    );
}
