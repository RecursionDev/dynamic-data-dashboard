package com.recursiondev.dashboard.repository;

import com.recursiondev.dashboard.dto.response.DatasetSummaryResponse;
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

    List<DatasetRecord> findByDatasetId(String datasetId);

    List<DatasetRecord> findByDatasetIdOrderByRecordDateDesc(String datasetId);

    Page<DatasetRecord> findByDatasetId(String datasetId, Pageable pageable);

    long countByDatasetId(String datasetId);

    void deleteByDatasetId(String datasetId);

    @Query("SELECT DISTINCT d.datasetId FROM DatasetRecord d ORDER BY d.datasetId ASC")
    List<String> findDistinctDatasetIds();

    // Workspace-scoped queries

    List<DatasetRecord> findByDatasetIdAndWorkspaceId(String datasetId, Long workspaceId);

    Page<DatasetRecord> findByDatasetIdAndWorkspaceId(String datasetId, Long workspaceId, Pageable pageable);

    @Query("""
            SELECT r FROM DatasetRecord r
            WHERE r.datasetId = :datasetId
              AND r.workspace.id = :workspaceId
              AND (
                   LOWER(COALESCE(r.dimension, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(r.secondaryDimension, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(r.metricName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
              )
            """)
    Page<DatasetRecord> searchByDatasetIdAndWorkspaceId(
            @Param("datasetId") String datasetId,
            @Param("workspaceId") Long workspaceId,
            @Param("search") String search,
            Pageable pageable
    );

    List<DatasetRecord> findByDatasetIdAndWorkspaceIdOrderByRecordDateDesc(String datasetId, Long workspaceId);

    List<DatasetRecord> findByWorkspaceId(Long workspaceId);

    Optional<DatasetRecord> findByIdAndWorkspaceId(Long recordId, Long workspaceId);

    boolean existsByDatasetIdAndWorkspaceId(String datasetId, Long workspaceId);

    long countByDatasetIdAndWorkspaceId(String datasetId, Long workspaceId);

    void deleteByDatasetIdAndWorkspaceId(String datasetId, Long workspaceId);

    @Query("""
            SELECT DISTINCT d.datasetId
            FROM DatasetRecord d
            WHERE d.workspace.id = :workspaceId
            ORDER BY d.datasetId ASC
            """)
    List<String> findDistinctDatasetIdsByWorkspaceId(@Param("workspaceId") Long workspaceId);

    @Query("""
            SELECT DISTINCT r.dimension FROM DatasetRecord r
            WHERE r.datasetId = :datasetId AND r.workspace.id = :workspaceId
              AND r.dimension IS NOT NULL AND TRIM(r.dimension) <> ''
            ORDER BY r.dimension ASC
            """)
    List<String> findDistinctDimensionsByDatasetIdAndWorkspaceId(
            @Param("datasetId") String datasetId,
            @Param("workspaceId") Long workspaceId
    );

    @Query("""
            SELECT DISTINCT r.metricName FROM DatasetRecord r
            WHERE r.datasetId = :datasetId AND r.workspace.id = :workspaceId
              AND r.metricName IS NOT NULL AND TRIM(r.metricName) <> ''
            ORDER BY r.metricName ASC
            """)
    List<String> findDistinctMetricNamesByDatasetIdAndWorkspaceId(
            @Param("datasetId") String datasetId,
            @Param("workspaceId") Long workspaceId
    );

    @Query("""
            SELECT DISTINCT r.secondaryDimension FROM DatasetRecord r
            WHERE r.datasetId = :datasetId AND r.workspace.id = :workspaceId
              AND r.secondaryDimension IS NOT NULL AND TRIM(r.secondaryDimension) <> ''
            ORDER BY r.secondaryDimension ASC
            """)
    List<String> findDistinctSecondaryDimensionsByDatasetIdAndWorkspaceId(
            @Param("datasetId") String datasetId,
            @Param("workspaceId") Long workspaceId
    );

    @Query("""
            SELECT new com.recursiondev.dashboard.dto.response.DatasetSummaryResponse(
                r.datasetId,
                COUNT(r),
                COALESCE(SUM(r.metricValue), 0.0)
            )
            FROM DatasetRecord r
            WHERE r.workspace.id = :workspaceId
            GROUP BY r.datasetId
            ORDER BY r.datasetId ASC
            """)
    List<DatasetSummaryResponse> findDatasetSummariesByWorkspaceId(@Param("workspaceId") Long workspaceId);
}
