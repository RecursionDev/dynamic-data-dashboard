package com.recursiondev.dashboard.dto.request;

import com.recursiondev.dashboard.enums.AggregationType;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public class DashboardQueryRequest {

    @NotNull(message = "workspaceId is required")
    @Positive
    private Long workspaceId;

    @NotBlank(message = "datasetId is required")
    @Size(max = 100)
    private String datasetId;

    private String groupByField;

    private String metricField;

    @NotNull(message = "aggregationType is required")
    private AggregationType aggregationType;

    private String filterField;

    private String filterValue;

    private Double minMetricValue;

    private Double maxMetricValue;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    private String sortOrder;
  
    @Min(value = 1, message = "Limit must be at least 1")
    @Max(value = 100, message = "Limit cannot exceed 100")
    private Integer limit;

    public DashboardQueryRequest() {
    }

    public DashboardQueryRequest(
            String datasetId,
            String groupByField,
            String metricField,
            AggregationType aggregationType) {

        this.datasetId = datasetId;
        this.groupByField = groupByField;
        this.metricField = metricField;
        this.aggregationType = aggregationType;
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

    public String getGroupByField() {
        return groupByField;
    }

    public void setGroupByField(String groupByField) {
        this.groupByField = groupByField;
    }

    public String getMetricField() {
        return metricField;
    }

    public void setMetricField(String metricField) {
        this.metricField = metricField;
    }

    public AggregationType getAggregationType() {
        return aggregationType;
    }

    public void setAggregationType(
            AggregationType aggregationType) {
        this.aggregationType = aggregationType;
    }

    public String getFilterField() {
        return filterField;
    }

    public void setFilterField(String filterField) {
        this.filterField = filterField;
    }

    public String getFilterValue() {
        return filterValue;
    }

    public void setFilterValue(String filterValue) {
        this.filterValue = filterValue;
    }

    public Double getMinMetricValue() {
        return minMetricValue;
    }

    public void setMinMetricValue(Double minMetricValue) {
        this.minMetricValue = minMetricValue;
    }

    public Double getMaxMetricValue() {
        return maxMetricValue;
    }

    public void setMaxMetricValue(Double maxMetricValue) {
        this.maxMetricValue = maxMetricValue;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    public String getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(String sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Integer getLimit() {
        return limit;
    }

    public void setLimit(Integer limit) {
        this.limit = limit;
    }
}