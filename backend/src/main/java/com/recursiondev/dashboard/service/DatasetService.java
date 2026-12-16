package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.config.CacheConfig;
import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import com.recursiondev.dashboard.repository.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class DatasetService {

    private final DatasetRecordRepository recordRepository;
    private final UserRepository userRepository;

    public DatasetService(
            DatasetRecordRepository recordRepository,
            UserRepository userRepository) {
        this.recordRepository = recordRepository;
        this.userRepository = userRepository;
    }

    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public DatasetRecordResponse createRecord(DatasetRecordRequest request, String email) {
        User owner = findOwner(email);
        DatasetRecord entity = toEntity(request, owner);
        return toResponse(recordRepository.save(entity));
    }

    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public List<DatasetRecordResponse> createRecordsBulk(
            List<DatasetRecordRequest> requests, String email) {
        User owner = findOwner(email);

        List<DatasetRecord> entities = requests.stream()
                .map(request -> toEntity(request, owner))
                .toList();

        return recordRepository.saveAll(entities).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DatasetRecordResponse> getRecordsByDatasetId(String datasetId, String email) {
        return recordRepository.findByDatasetIdAndOwner_Email(datasetId, email).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countRecords(String datasetId, String email) {
        return recordRepository.countByDatasetIdAndOwner_Email(datasetId, email);
    }

    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public void deleteDataset(String datasetId, String email) {
        recordRepository.deleteByDatasetIdAndOwner_Email(datasetId, email);
    }

    @Transactional(readOnly = true)
    public boolean ownsDataset(String datasetId, String email) {
        return recordRepository.existsByDatasetIdAndOwner_Email(datasetId, email);
    }

    private User findOwner(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Authenticated user not found"));
    }

    private DatasetRecord toEntity(DatasetRecordRequest req, User owner) {
        DatasetRecord record = new DatasetRecord();
        record.setDatasetId(req.getDatasetId());
        record.setOwner(owner);
        record.setDimension(req.getDimension());
        record.setMetricName(req.getMetricName() != null ? req.getMetricName() : "value");
        record.setMetricValue(req.getMetricValue() != null ? req.getMetricValue() : 0.0);
        record.setSecondaryDimension(req.getSecondaryDimension());
        record.setRecordDate(req.getRecordDate());
        return record;
    }

    private DatasetRecordResponse toResponse(DatasetRecord record) {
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
