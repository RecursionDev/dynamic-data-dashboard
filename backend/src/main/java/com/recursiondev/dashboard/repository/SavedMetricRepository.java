package com.recursiondev.dashboard.repository;

import com.recursiondev.dashboard.entity.SavedMetric;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedMetricRepository
        extends JpaRepository<SavedMetric, String> {

    List<SavedMetric>
    findByDataset_Workspace_IdOrderByUpdatedAtDesc(
            Long workspaceId
    );

    Optional<SavedMetric>
    findByIdAndDataset_Workspace_Id(
            String id,
            Long workspaceId
    );
}