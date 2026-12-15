package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.config.CacheConfig;
import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class DatasetService {

    private final DatasetRecordRepository recordRepository;
    private final AccessService accessService;

    public DatasetService(
            DatasetRecordRepository recordRepository,
            AccessService accessService) {

        this.recordRepository = recordRepository;
        this.accessService = accessService;
    }

    // Get authenticated user's email

    private String getCurrentUserEmail() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(
                authentication.getName())) {

            throw new AccessDeniedException(
                    "Authentication required");
        }

        return authentication.getName();
    }

    // Verify workspace ownership

    private Workspace verifyWorkspace(Long workspaceId) {

        if (workspaceId == null || workspaceId <= 0) {
            throw new IllegalArgumentException(
                    "Valid workspaceId is required");
        }

        return accessService.verifyWorkspaceAccess(
                workspaceId,
                getCurrentUserEmail()
        );
    }

    // Create a single dataset record

    @CacheEvict(
            value = {
                    CacheConfig.QUERY_CACHE,
                    CacheConfig.METRIC_CACHE
            },
            allEntries = true
    )
    public DatasetRecordResponse createRecord(
            DatasetRecordRequest request) {

        Workspace workspace =
                verifyWorkspace(request.getWorkspaceId());

        DatasetRecord entity = toEntity(request);

        entity.setWorkspace(workspace);

        DatasetRecord saved =
                recordRepository.save(entity);

        return toResponse(saved);
    }

    // Create multiple dataset records

    @CacheEvict(
            value = {
                    CacheConfig.QUERY_CACHE,
                    CacheConfig.METRIC_CACHE
            },
            allEntries = true
    )
    public List<DatasetRecordResponse> createRecordsBulk(
            List<DatasetRecordRequest> requests) {

        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException(
                    "Dataset records cannot be empty");
        }

        Long workspaceId =
                requests.get(0).getWorkspaceId();

        Workspace workspace =
                verifyWorkspace(workspaceId);

        List<DatasetRecord> entities = requests.stream()
                .map(request -> {

                    if (!workspaceId.equals(
                            request.getWorkspaceId())) {

                        throw new IllegalArgumentException(
                                "All records must belong "
                                        + "to the same workspace");
                    }

                    DatasetRecord record = toEntity(request);

                    record.setWorkspace(workspace);

                    return record;
                })
                .collect(Collectors.toList());

        return recordRepository.saveAll(entities)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // Get records belonging to a workspace and dataset

    @Transactional(readOnly = true)
    public List<DatasetRecordResponse> getRecordsByDatasetId(
            String datasetId, Long workspaceId) {

        verifyWorkspace(workspaceId);

        return recordRepository
                .findByDatasetIdAndWorkspaceId(
                        datasetId, workspaceId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // Count dataset records

    @Transactional(readOnly = true)
    public long countRecords(
            String datasetId, Long workspaceId) {

        verifyWorkspace(workspaceId);

        return recordRepository
                .countByDatasetIdAndWorkspaceId(
                        datasetId, workspaceId);
    }

    // Delete an entire dataset

    @CacheEvict(
            value = {
                    CacheConfig.QUERY_CACHE,
                    CacheConfig.METRIC_CACHE
            },
            allEntries = true
    )
    public void deleteDataset(
            String datasetId, Long workspaceId) {

        verifyWorkspace(workspaceId);

        if (!recordRepository
                .existsByDatasetIdAndWorkspaceId(
                        datasetId, workspaceId)) {

            throw new EntityNotFoundException(
                    "Dataset not found");
        }

        recordRepository
                .deleteByDatasetIdAndWorkspaceId(
                        datasetId, workspaceId);
    }

    // Delete an individual dataset record

    @CacheEvict(
            value = {
                    CacheConfig.QUERY_CACHE,
                    CacheConfig.METRIC_CACHE
            },
            allEntries = true
    )
    public void deleteRecord(
            Long recordId, Long workspaceId) {

        verifyWorkspace(workspaceId);

        DatasetRecord record = recordRepository
                .findByIdAndWorkspaceId(
                        recordId, workspaceId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Dataset record not found"));

        recordRepository.delete(record);
    }

    // Get all dataset IDs in a workspace

    @Transactional(readOnly = true)
    public List<String> getAllDatasetIds(
            Long workspaceId) {

        verifyWorkspace(workspaceId);

        return recordRepository
                .findDistinctDatasetIdsByWorkspaceId(
                        workspaceId);
    }

    // Get records sorted by date

    @Transactional(readOnly = true)
    public List<DatasetRecord> getRecordsSortedByDate(
            String datasetId, Long workspaceId) {

        verifyWorkspace(workspaceId);

        return recordRepository
                .findByDatasetIdAndWorkspaceIdOrderByRecordDateDesc(
                        datasetId, workspaceId);
    }

    // Check whether a dataset exists in a workspace

    @Transactional(readOnly = true)
    public boolean datasetExists(
            String datasetId, Long workspaceId) {

        verifyWorkspace(workspaceId);

        return recordRepository
                .existsByDatasetIdAndWorkspaceId(
                        datasetId, workspaceId);
    }

    // Convert request into entity

    private DatasetRecord toEntity(
            DatasetRecordRequest request) {

        if (request.getDatasetId() == null
                || request.getDatasetId().isBlank()) {

            throw new IllegalArgumentException(
                    "Dataset ID is required");
        }

        if (request.getMetricValue() == null
                || !Double.isFinite(
                request.getMetricValue())) {

            throw new IllegalArgumentException(
                    "Valid metric value is required");
        }

        DatasetRecord record = new DatasetRecord();

        record.setDatasetId(request.getDatasetId());

        record.setDimension(request.getDimension());

        record.setMetricName(
                request.getMetricName() != null
                        ? request.getMetricName()
                        : "value"
        );

        record.setMetricValue(request.getMetricValue());

        record.setSecondaryDimension(
                request.getSecondaryDimension());

        record.setRecordDate(request.getRecordDate());

        return record;
    }

    // Convert entity into response

    private DatasetRecordResponse toResponse(
            DatasetRecord record) {

        return new DatasetRecordResponse(
                record.getId(),
                record.getDatasetId(),
                record.getDimension(),
                record.getMetricName(),
                record.getMetricValue(),
                record.getSecondaryDimension(),
                record.getRecordDate(),
                record.getCreatedAt()
        );
    }
}

