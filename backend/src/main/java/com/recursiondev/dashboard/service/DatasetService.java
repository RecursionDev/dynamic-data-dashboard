package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.config.CacheConfig;
import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.dto.response.DatasetSchemaResponse;
import com.recursiondev.dashboard.dto.response.DatasetSummaryResponse;
import com.recursiondev.dashboard.dto.response.PagedResponse;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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

    public DatasetService(DatasetRecordRepository recordRepository) {
        this.recordRepository = recordRepository;
    }

    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public DatasetRecordResponse createRecord(DatasetRecordRequest request) {
        DatasetRecord entity = toEntity(request);
        DatasetRecord saved = recordRepository.save(entity);
        return toResponse(saved);
    }

    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public List<DatasetRecordResponse> createRecordsBulk(List<DatasetRecordRequest> requests) {
        List<DatasetRecord> entities = requests.stream()
                .map(this::toEntity)
                .collect(Collectors.toList());
        List<DatasetRecord> saved = recordRepository.saveAll(entities);
        return saved.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Parses an uploaded UTF-8 CSV file into DatasetRecord rows for the target datasetId.
     * Supports standard header names (dimension, metricName, metricValue, secondaryDimension)
     * as well as headerless rows formatted as: dimension, metricValue[, metricName[, secondaryDimension]].
     */
    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public List<DatasetRecordResponse> importCsv(String datasetId, MultipartFile file) {
        if (datasetId == null || datasetId.isBlank()) {
            throw new BadRequestException("datasetId must not be blank");
        }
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
                recordsToSave.add(buildPositionalRecord(datasetId.trim(), firstColumns, 1));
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
    public List<DatasetSummaryResponse> getDatasetSummaries() {
        return recordRepository.findDatasetSummaries();
    }

    @Transactional(readOnly = true)
    public List<String> getAllDatasetIds() {
        return recordRepository.findDistinctDatasetIds();
    }

    @Transactional(readOnly = true)
    public DatasetSchemaResponse getDatasetSchema(String datasetId) {
        if (datasetId == null || datasetId.isBlank()) {
            throw new BadRequestException("datasetId must not be blank");
        }
        String trimmedId = datasetId.trim();
        long count = recordRepository.countByDatasetId(trimmedId);
        if (count == 0) {
            throw new ResourceNotFoundException("Dataset not found with id: " + trimmedId);
        }

        return new DatasetSchemaResponse(
                trimmedId,
                count,
                recordRepository.findDistinctDimensionsByDatasetId(trimmedId),
                recordRepository.findDistinctMetricNamesByDatasetId(trimmedId),
                recordRepository.findDistinctSecondaryDimensionsByDatasetId(trimmedId)
        );
    }

    @Transactional(readOnly = true)
    public List<DatasetRecordResponse> getRecordsByDatasetId(String datasetId) {
        return recordRepository.findByDatasetId(datasetId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PagedResponse<DatasetRecordResponse> getRecordsByDatasetIdPaged(
            String datasetId,
            String search,
            int page,
            int size
    ) {
        if (datasetId == null || datasetId.isBlank()) {
            throw new BadRequestException("datasetId must not be blank");
        }
        if (page < 0 || size <= 0) {
            throw new BadRequestException("page must be >= 0 and size must be > 0");
        }

        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.ASC, "id"));
        Page<DatasetRecord> resultPage = (search == null || search.isBlank())
                ? recordRepository.findByDatasetId(datasetId.trim(), pageable)
                : recordRepository.searchByDatasetId(datasetId.trim(), search.trim(), pageable);

        return PagedResponse.from(resultPage.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public long countRecords(String datasetId) {
        return recordRepository.countByDatasetId(datasetId);
    }

    @CacheEvict(value = {CacheConfig.QUERY_CACHE, CacheConfig.METRIC_CACHE}, allEntries = true)
    public void deleteDataset(String datasetId) {
        recordRepository.deleteByDatasetId(datasetId);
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
        // Only treat row as header if it contains an explicit dimension or value column name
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

    private DatasetRecord toEntity(DatasetRecordRequest req) {
        DatasetRecord record = new DatasetRecord();
        record.setDatasetId(req.getDatasetId());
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
