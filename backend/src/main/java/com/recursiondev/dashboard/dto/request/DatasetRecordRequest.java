package com.recursiondev.dashboard.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class DatasetRecordRequest {

    @NotNull(message = "workspaceId is required")
    @Positive(message = "workspaceId must be positive")
    private Long workspaceId;

    @NotBlank(message = "datasetId is required")
    @Size(max = 100)
    private String datasetId;

    @Size(max = 150)
    private String dimension;

    @Size(max = 100)
    private String metricName;

    @NotNull(message = "metricValue is required")
    private Double metricValue;

    @Size(max = 150)
    private String secondaryDimension;

    private LocalDateTime recordDate;

    public DatasetRecordRequest() {
    }

    public DatasetRecordRequest(String datasetId,
                                String dimension,
                                String metricName,
                                Double metricValue) {

        this.datasetId = datasetId;
        this.dimension = dimension;
        this.metricName = metricName;
        this.metricValue = metricValue;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public void setWorkspaceId(Long workspaceId) {
        this.workspaceId = workspaceId;
    }

    public String getDatasetId() {
        return datasetId;
    }

    public void setDatasetId(String datasetId) {
        this.datasetId = datasetId;
    }

    public String getDimension() {
        return dimension;
    }

    public void setDimension(String dimension) {
        this.dimension = dimension;
    }

    public String getMetricName() {
        return metricName;
    }

    public void setMetricName(String metricName) {
        this.metricName = metricName;
    }

    public Double getMetricValue() {
        return metricValue;
    }

    public void setMetricValue(Double metricValue) {
        this.metricValue = metricValue;
    }

    public String getSecondaryDimension() {
        return secondaryDimension;
    }

    public void setSecondaryDimension(String secondaryDimension) {
        this.secondaryDimension = secondaryDimension;
    }

    public LocalDateTime getRecordDate() {
        return recordDate;
    }

    public void setRecordDate(LocalDateTime recordDate) {
        this.recordDate = recordDate;
    }
}