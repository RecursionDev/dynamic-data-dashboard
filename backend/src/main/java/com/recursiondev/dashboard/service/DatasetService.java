package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.config.CacheConfig;
import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.dto.response.DatasetSchemaResponse;
import com.recursiondev.dashboard.dto.response.DatasetSummaryResponse;
import com.recursiondev.dashboard.dto.response.PagedResponse;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class DatasetService {

    private final DatasetRecordRepository recordRepository;
    private final AccessService accessService;

    public DatasetService(
            DatasetRecordRepository recordRepository,
            AccessService accessService
    ) {
        this.recordRepository = recordRepository;
        this.accessService = accessService;
    }

    private String getCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException("Authentication required");
        }
        return authentication.getName();
    }

    private Workspace verifyWorkspace(Long workspaceId) {
        if (workspaceId == null || workspaceId <= 0) {
            throw new IllegalArgumentException("Valid workspaceId is required");
        }
        return accessService.verifyWorkspaceAccess(workspaceId, getCurrentUserEmail());
    }

    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public DatasetRecordResponse createRecord(DatasetRecordRequest request) {
        Workspace workspace = verifyWorkspace(request.getWorkspaceId());
        DatasetRecord entity = toEntity(request);
        entity.setWorkspace(workspace);
        DatasetRecord saved = recordRepository.save(entity);
        return toResponse(saved);
    }

    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public List<DatasetRecordResponse> createRecordsBulk(List<DatasetRecordRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException("Records list cannot be empty");
        }
        Long workspaceId = requests.get(0).getWorkspaceId();
        Workspace workspace = verifyWorkspace(workspaceId);

        List<DatasetRecord> entities = requests.stream()
                .map(request -> {
                    if (!workspaceId.equals(request.getWorkspaceId())) {
                        throw new IllegalArgumentException("All records in bulk upload must belong to the same workspace");
                    }
                    DatasetRecord record = toEntity(request);
                    record.setWorkspace(workspace);
                    return record;
                })
                .collect(Collectors.toList());

        return recordRepository.saveAll(entities).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Imports a UTF-8 CSV file into a workspace-scoped dataset.
     */
    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public List<DatasetRecordResponse> importCsv(String datasetId, Long workspaceId, MultipartFile file) {
        if (datasetId == null || datasetId.isBlank()) {
            throw new BadRequestException("datasetId must not be blank");
        }
        Workspace workspace = verifyWorkspace(workspaceId);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("CSV file must not be empty");
        }

        List<DatasetRecord> recordsToSave = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String firstLine = nextNonBlankLine(reader);
            if (firstLine == null) {
                throw new BadRequestException("CSV file contains no data");
            }

            List<String> firstColumns = parseCsvLine(firstLine);
            Map<String, Integer> headerIndex = detectHeaderColumns(firstColumns);

            if (headerIndex.isEmpty()) {
                DatasetRecord record = buildPositionalRecord(datasetId.trim(), firstColumns, 1);
                record.setWorkspace(workspace);
                recordsToSave.add(record);
            }

            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                List<String> cols = parseCsvLine(line);
                DatasetRecord record = headerIndex.isEmpty()
                        ? buildPositionalRecord(datasetId.trim(), cols, lineNumber)
                        : buildHeaderMappedRecord(datasetId.trim(), cols, headerIndex, lineNumber);
                record.setWorkspace(workspace);
                recordsToSave.add(record);
            }
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded CSV file");
        }

        if (recordsToSave.isEmpty()) {
            throw new BadRequestException("CSV file contains no record rows");
        }

        return recordRepository.saveAll(recordsToSave).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<DatasetRecordResponse> getRecordsByDatasetId(String datasetId, Long workspaceId) {
        verifyWorkspace(workspaceId);
        return recordRepository.findByDatasetIdAndWorkspaceId(datasetId, workspaceId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PagedResponse<DatasetRecordResponse> getRecordsByDatasetIdPaged(
            String datasetId,
            Long workspaceId,
            String search,
            int page,
            int size
    ) {
        if (datasetId == null || datasetId.isBlank()) {
            throw new BadRequestException("datasetId must not be blank");
        }
        verifyWorkspace(workspaceId);
        if (page < 0 || size <= 0) {
            throw new BadRequestException("page must be >= 0 and size must be > 0");
        }

        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.ASC, "id"));
        Page<DatasetRecord> resultPage = (search == null || search.isBlank())
                ? recordRepository.findByDatasetIdAndWorkspaceId(datasetId.trim(), workspaceId, pageable)
                : recordRepository.searchByDatasetIdAndWorkspaceId(datasetId.trim(), workspaceId, search.trim(), pageable);

        return PagedResponse.from(resultPage.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public long countRecords(String datasetId, Long workspaceId) {
        verifyWorkspace(workspaceId);
        return recordRepository.countByDatasetIdAndWorkspaceId(datasetId, workspaceId);
    }

    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public void deleteDataset(String datasetId, Long workspaceId) {
        verifyWorkspace(workspaceId);
        if (!recordRepository.existsByDatasetIdAndWorkspaceId(datasetId, workspaceId)) {
            throw new EntityNotFoundException("Dataset not found");
        }
        recordRepository.deleteByDatasetIdAndWorkspaceId(datasetId, workspaceId);
    }

    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public void deleteRecord(Long recordId, Long workspaceId) {
        verifyWorkspace(workspaceId);
        DatasetRecord record = recordRepository.findByIdAndWorkspaceId(recordId, workspaceId)
                .orElseThrow(() -> new EntityNotFoundException("Dataset record not found"));
        recordRepository.delete(record);
    }

    @Transactional(readOnly = true)
    public List<String> getAllDatasetIds(Long workspaceId) {
        verifyWorkspace(workspaceId);
        return recordRepository.findDistinctDatasetIdsByWorkspaceId(workspaceId);
    }

    @Transactional(readOnly = true)
    public List<DatasetSummaryResponse> getDatasetSummaries(Long workspaceId) {
        verifyWorkspace(workspaceId);
        return recordRepository.findDatasetSummariesByWorkspaceId(workspaceId);
    }

    @Transactional(readOnly = true)
    public DatasetSchemaResponse getDatasetSchema(String datasetId, Long workspaceId) {
        if (datasetId == null || datasetId.isBlank()) {
            throw new BadRequestException("datasetId must not be blank");
        }
        verifyWorkspace(workspaceId);

        String trimmedId = datasetId.trim();
        long count = recordRepository.countByDatasetIdAndWorkspaceId(trimmedId, workspaceId);
        if (count == 0) {
            throw new ResourceNotFoundException("Dataset not found with id: " + trimmedId);
        }

        return new DatasetSchemaResponse(
                trimmedId,
                count,
                recordRepository.findDistinctDimensionsByDatasetIdAndWorkspaceId(trimmedId, workspaceId),
                recordRepository.findDistinctMetricNamesByDatasetIdAndWorkspaceId(trimmedId, workspaceId),
                recordRepository.findDistinctSecondaryDimensionsByDatasetIdAndWorkspaceId(trimmedId, workspaceId)
        );
    }

    @Transactional(readOnly = true)
    public List<DatasetRecord> getRecordsSortedByDate(String datasetId, Long workspaceId) {
        verifyWorkspace(workspaceId);
        return recordRepository.findByDatasetIdAndWorkspaceIdOrderByRecordDateDesc(datasetId, workspaceId);
    }

    @Transactional(readOnly = true)
    public boolean datasetExists(String datasetId, Long workspaceId) {
        verifyWorkspace(workspaceId);
        return recordRepository.existsByDatasetIdAndWorkspaceId(datasetId, workspaceId);
    }

    private String nextNonBlankLine(BufferedReader reader) throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            if (!line.isBlank()) {
                return line;
            }
        }
        return null;
    }

    private Map<String, Integer> detectHeaderColumns(List<String> columns) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < columns.size(); i++) {
            String key = columns.get(i).trim().toLowerCase().replaceAll("[\\s_-]+", "");
            if (key.equals("dimension") || key.equals("category") || key.equals("group")
                    || key.equals("metricname") || key.equals("metric")
                    || key.equals("metricvalue") || key.equals("value")
                    || key.equals("secondarydimension")) {
                map.put(key, i);
            }
        }
        boolean hasKnownHeader = map.containsKey("dimension") || map.containsKey("category")
                || map.containsKey("metricvalue") || map.containsKey("value");
        return hasKnownHeader ? map : Collections.emptyMap();
    }

    private DatasetRecord buildHeaderMappedRecord(
            String datasetId,
            List<String> cols,
            Map<String, Integer> headerIndex,
            int lineNumber
    ) {
        Integer dimIdx = firstPresentIndex(headerIndex, "dimension", "category", "group");
        Integer valIdx = firstPresentIndex(headerIndex, "metricvalue", "value");
        Integer nameIdx = firstPresentIndex(headerIndex, "metricname", "metric");
        Integer secIdx = headerIndex.get("secondarydimension");

        if (valIdx == null || valIdx >= cols.size()) {
            throw new BadRequestException("Missing metricValue column on CSV line " + lineNumber);
        }

        String dimension = getColumnValue(cols, dimIdx, "UNKNOWN");
        String metricName = getColumnValue(cols, nameIdx, "value");
        String secondaryDimension = secIdx != null ? getColumnValue(cols, secIdx, null) : null;
        double metricValue = parseDoubleOrThrow(cols.get(valIdx), lineNumber);

        return createRecordEntity(datasetId, dimension, metricName, metricValue, secondaryDimension);
    }

    private DatasetRecord buildPositionalRecord(String datasetId, List<String> cols, int lineNumber) {
        if (cols.size() < 2) {
            throw new BadRequestException("CSV line " + lineNumber + " must have at least dimension and metricValue");
        }
        String dimension = cols.get(0).isBlank() ? "UNKNOWN" : cols.get(0).trim();
        double metricValue = parseDoubleOrThrow(cols.get(1), lineNumber);
        String metricName = cols.size() >= 3 && !cols.get(2).isBlank() ? cols.get(2).trim() : "value";
        String secondaryDimension = cols.size() >= 4 && !cols.get(3).isBlank() ? cols.get(3).trim() : null;
        return createRecordEntity(datasetId, dimension, metricName, metricValue, secondaryDimension);
    }

    private DatasetRecord createRecordEntity(
            String datasetId,
            String dimension,
            String metricName,
            double metricValue,
            String secondaryDimension
    ) {
        DatasetRecord record = new DatasetRecord();
        record.setDatasetId(datasetId);
        record.setDimension(dimension);
        record.setMetricName(metricName);
        record.setMetricValue(metricValue);
        record.setSecondaryDimension(secondaryDimension);
        return record;
    }

    private Integer firstPresentIndex(Map<String, Integer> map, String... keys) {
        for (String key : keys) {
            if (map.containsKey(key)) {
                return map.get(key);
            }
        }
        return null;
    }

    private String getColumnValue(List<String> cols, Integer idx, String fallback) {
        if (idx == null || idx >= cols.size()) {
            return fallback;
        }
        String raw = cols.get(idx).trim();
        return raw.isEmpty() ? fallback : raw;
    }

    private double parseDoubleOrThrow(String raw, int lineNumber) {
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid numeric metricValue '" + raw + "' on CSV line " + lineNumber);
        }
    }

    private List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        fields.add(current.toString().trim());
        return fields;
    }

    private DatasetRecord toEntity(DatasetRecordRequest request) {
        if (request.getDatasetId() == null || request.getDatasetId().isBlank()) {
            throw new IllegalArgumentException("Dataset ID is required");
        }
        if (request.getMetricValue() == null || !Double.isFinite(request.getMetricValue())) {
            throw new IllegalArgumentException("Valid metric value is required");
        }

        DatasetRecord record = new DatasetRecord();
        record.setDatasetId(request.getDatasetId());
        record.setDimension(request.getDimension());
        record.setMetricName(request.getMetricName() != null ? request.getMetricName() : "value");
        record.setMetricValue(request.getMetricValue());
        record.setSecondaryDimension(request.getSecondaryDimension());
        record.setRecordDate(request.getRecordDate());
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
