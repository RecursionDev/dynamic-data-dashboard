
package com.recursiondev.dashboard.repository;

import com.recursiondev.dashboard.entity.DatasetRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Pageable;
import java.util.List;

@Repository
public interface DatasetRecordRepository extends
        JpaRepository<DatasetRecord, Long>,
        JpaSpecificationExecutor<DatasetRecord> {

    // Retrieve all records belonging to a dataset
    List<DatasetRecord> findByDatasetId(String datasetId);

    // Retrieve records sorted by date: newest first
    List<DatasetRecord> findByDatasetIdOrderByRecordDateDesc(String datasetId);

    // Count records belonging to a dataset
    long countByDatasetId(String datasetId);

    // Delete all records belonging to a dataset
    void deleteByDatasetId(String datasetId);

    @Query("SELECT DISTINCT d.datasetId FROM DatasetRecord d")
    List<String> findDistinctDatasetIds();
    List<DatasetRecord> findByDatasetIdOrderByRecordDateDesc(String datasetId);
    Page<DatasetRecord> findByDatasetId(
            String datasetId,
            Pageable pageable
    );
}
