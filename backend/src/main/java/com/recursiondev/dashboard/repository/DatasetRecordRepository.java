package com.recursiondev.dashboard.repository;

import com.recursiondev.dashboard.dto.response.DatasetSummaryResponse;
import com.recursiondev.dashboard.entity.DatasetRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DatasetRecordRepository extends JpaRepository<DatasetRecord, Long>, JpaSpecificationExecutor<DatasetRecord> {

    List<DatasetRecord> findByDatasetId(String datasetId);

    long countByDatasetId(String datasetId);

    void deleteByDatasetId(String datasetId);

    @Query("""
            SELECT new com.recursiondev.dashboard.dto.response.DatasetSummaryResponse(
                r.datasetId,
                COUNT(r),
                COALESCE(SUM(r.metricValue), 0.0)
            )
            FROM DatasetRecord r
            GROUP BY r.datasetId
            ORDER BY r.datasetId ASC
            """)
    List<DatasetSummaryResponse> findDatasetSummaries();
}
