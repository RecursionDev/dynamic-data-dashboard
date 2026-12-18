package com.recursiondev.dashboard.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recursiondev.dashboard.entity.SavedMetric;
import com.recursiondev.dashboard.entity.UploadedDataset;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.SavedMetricRepository;
import com.recursiondev.dashboard.repository.UploadedDatasetRepository;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class SavedMetricService {

    private final SavedMetricRepository metricRepository;
    private final UploadedDatasetRepository datasetRepository;
    private final AccessService accessService;
    private final ObjectMapper mapper;
    private final JdbcTemplate jdbcTemplate;

    public SavedMetricService(
            SavedMetricRepository metricRepository,
            UploadedDatasetRepository datasetRepository,
            AccessService accessService,
            ObjectMapper mapper,
            JdbcTemplate jdbcTemplate
    ) {
        this.metricRepository = metricRepository;
        this.datasetRepository = datasetRepository;
        this.accessService = accessService;
        this.mapper = mapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    // Request DTO
    public record MetricRequest(

            @NotBlank
            @Size(max = 60)
            String name,

            @NotBlank
            @Size(max = 36)
            String datasetId,

            @NotBlank
            String column,

            @NotNull
            AggregationType operation

    ) {}

    // Response DTO
    public record MetricResponse(
            String id,
            Long workspaceId,
            String datasetId,
            String name,
            String column,
            AggregationType operation,
            BigDecimal value,
            Instant createdAt,
            Instant updatedAt
    ) {}

    // Create metric
    public MetricResponse create(
            Long workspaceId,
            MetricRequest request
    ) {
        accessService.verifyWorkspaceAccess(workspaceId);

        UploadedDataset dataset =
                findDataset(workspaceId, request.datasetId());

        BigDecimal value = calculate(
                dataset,
                request.column(),
                request.operation()
        );

        SavedMetric metric = new SavedMetric(
                dataset,
                request.name().trim(),
                request.column(),
                request.operation()
        );

        return response(
                metricRepository.saveAndFlush(metric),
                value
        );
    }

    // Get all saved metrics
    @Transactional(readOnly = true)
    public List<MetricResponse> list(Long workspaceId) {

        accessService.verifyWorkspaceAccess(workspaceId);

        return metricRepository
                .findByDataset_Workspace_IdOrderByUpdatedAtDesc(
                        workspaceId
                )
                .stream()
                .map(metric -> response(
                        metric,
                        calculate(
                                metric.getDataset(),
                                metric.getColumn(),
                                metric.getOperation()
                        )
                ))
                .toList();
    }

    // Update metric
    public MetricResponse update(
            Long workspaceId,
            String metricId,
            MetricRequest request
    ) {
        accessService.verifyWorkspaceAccess(workspaceId);

        SavedMetric metric =
                findMetric(workspaceId, metricId);

        UploadedDataset dataset =
                findDataset(workspaceId, request.datasetId());

        BigDecimal value = calculate(
                dataset,
                request.column(),
                request.operation()
        );

        metric.update(
                dataset,
                request.name().trim(),
                request.column(),
                request.operation()
        );

        return response(
                metricRepository.saveAndFlush(metric),
                value
        );
    }

    // Delete metric
    public void delete(
            Long workspaceId,
            String metricId
    ) {
        accessService.verifyWorkspaceAccess(workspaceId);

        metricRepository.delete(
                findMetric(workspaceId, metricId)
        );
    }

    private UploadedDataset findDataset(
            Long workspaceId,
            String datasetId
    ) {
        return datasetRepository
                .findByIdAndWorkspace_Id(
                        datasetId,
                        workspaceId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Dataset not found"
                        )
                );
    }

    private SavedMetric findMetric(
            Long workspaceId,
            String metricId
    ) {
        return metricRepository
                .findByIdAndDataset_Workspace_Id(
                        metricId,
                        workspaceId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Metric not found"
                        )
                );
    }

    // Get CSV column names
    private List<String> getHeaders(
            UploadedDataset dataset
    ) {
        try {
            return mapper.readValue(
                    dataset.getHeadersJson(),
                    new TypeReference<List<String>>() {}
            );

        } catch (JsonProcessingException ex) {

            throw new IllegalStateException(
                    "Unable to read dataset headers",
                    ex
            );
        }
    }

    // Dynamic PostgreSQL aggregation
    private BigDecimal calculate(
            UploadedDataset dataset,
            String column,
            AggregationType operation
    ) {
        List<String> headers = getHeaders(dataset);

        int columnIndex = headers.indexOf(column);

        if (columnIndex < 0) {
            throw new BadRequestException(
                    "Invalid dataset column"
            );
        }

        String sql = """
                WITH cells AS (
                    SELECT NULLIF(
                        regexp_replace(
                            row_json::jsonb ->> CAST(? AS integer),
                            '^[[:space:]]+|[[:space:]]+$',
                            '',
                            'g'
                        ),
                        ''
                    ) AS value
                    FROM uploaded_dataset_rows
                    WHERE dataset_id = ?
                ),
                typed AS (
                    SELECT value,
                        CASE
                            WHEN length(value) <= 1000
                            AND value ~
                            '^[+-]?([0-9]+([.][0-9]*)?|[.][0-9]+)([eE][+-]?[0-9]{1,3})?$'
                            THEN CAST(value AS numeric)
                            ELSE NULL
                        END AS number
                    FROM cells
                )
                SELECT
                    COUNT(value) AS value_count,
                    COUNT(number) AS numeric_count,
                    SUM(number) AS total,
                    AVG(number) AS average,
                    MIN(number) AS minimum,
                    MAX(number) AS maximum
                FROM typed
                """;

        return jdbcTemplate.queryForObject(
                sql,
                (rs, rowNum) -> {

                    long count =
                            rs.getLong("value_count");

                    long numericCount =
                            rs.getLong("numeric_count");

                    if (operation == AggregationType.COUNT) {
                        return BigDecimal.valueOf(count);
                    }

                    if (numericCount == 0
                            || numericCount != count) {

                        throw new BadRequestException(
                                operation.name()
                                        + " requires a numeric column"
                        );
                    }

                    return switch (operation) {
                        case SUM ->
                                rs.getBigDecimal("total");

                        case AVG ->
                                rs.getBigDecimal("average");

                        case MIN ->
                                rs.getBigDecimal("minimum");

                        case MAX ->
                                rs.getBigDecimal("maximum");

                        case COUNT ->
                                BigDecimal.valueOf(count);
                    };
                },
                columnIndex,
                dataset.getId()
        );
    }

    private MetricResponse response(
            SavedMetric metric,
            BigDecimal value
    ) {
        return new MetricResponse(
                metric.getId(),
                metric.getDataset()
                        .getWorkspace().getId(),
                metric.getDataset().getId(),
                metric.getName(),
                metric.getColumn(),
                metric.getOperation(),
                value,
                metric.getCreatedAt(),
                metric.getUpdatedAt()
        );
    }
}