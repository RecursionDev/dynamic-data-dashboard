package com.recursiondev.dashboard.repository;

import com.recursiondev.dashboard.entity.DatasetRecord;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DatasetRecordRepository
        extends JpaRepository<DatasetRecord, Long>,
        JpaSpecificationExecutor<DatasetRecord> {

    // ==========================================
    // EXISTING DATASET METHODS
    // ==========================================

    List<DatasetRecord> findByDatasetId(
            String datasetId
    );

    List<DatasetRecord> findByDatasetIdOrderByRecordDateDesc(
            String datasetId
    );

    long countByDatasetId(String datasetId);

    void deleteByDatasetId(String datasetId);

    @Query("SELECT DISTINCT d.datasetId FROM DatasetRecord d")
    List<String> findDistinctDatasetIds();

    Page<DatasetRecord> findByDatasetId(
            String datasetId,
            Pageable pageable
    );

    // ==========================================
    // WORKSPACE-SPECIFIC DATASET METHODS
    // ==========================================

    List<DatasetRecord> findByDatasetIdAndWorkspaceId(
            String datasetId,
            Long workspaceId
    );

    List<DatasetRecord>
    findByDatasetIdAndWorkspaceIdOrderByRecordDateDesc(
            String datasetId,
            Long workspaceId
    );

    List<DatasetRecord> findByWorkspaceId(
            Long workspaceId
    );

    Optional<DatasetRecord> findByIdAndWorkspaceId(
            Long recordId,
            Long workspaceId
    );

    boolean existsByDatasetIdAndWorkspaceId(
            String datasetId,
            Long workspaceId
    );

    long countByDatasetIdAndWorkspaceId(
            String datasetId,
            Long workspaceId
    );

    void deleteByDatasetIdAndWorkspaceId(
            String datasetId,
            Long workspaceId
    );

    // ==========================================
    // WORKSPACE-SPECIFIC DATASET PAGINATION
    // ==========================================

    Page<DatasetRecord> findByDatasetIdAndWorkspaceId(
            String datasetId,
            Long workspaceId,
            Pageable pageable
    );

    // ==========================================
    // DISTINCT DATASET IDS BY WORKSPACE
    // ==========================================

    @Query("""
            SELECT DISTINCT d.datasetId
            FROM DatasetRecord d
            WHERE d.workspace.id = :workspaceId
            """)
    List<String> findDistinctDatasetIdsByWorkspaceId(
            @Param("workspaceId") Long workspaceId
    );
}