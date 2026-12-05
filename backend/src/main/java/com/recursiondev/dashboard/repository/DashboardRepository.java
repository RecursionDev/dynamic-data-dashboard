package com.recursiondev.dashboard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.recursiondev.dashboard.entity.Dashboard;

public interface DashboardRepository extends JpaRepository<Dashboard, Long> {

    List<Dashboard> findByWorkspace_IdAndWorkspace_Owner_Email(
            Long workspaceId, String email);

    Optional<Dashboard> findByIdAndWorkspace_Owner_Email(
            Long id, String email);

    List<Dashboard> findByWorkspace_Owner_EmailAndTitleContainingIgnoreCase(
            String email, String title);

    Page<Dashboard> findByWorkspace_Owner_Email(
            String email, Pageable pageable);

    List<Dashboard> findByWorkspace_Owner_EmailOrderByTitleAsc(
            String email);
}
