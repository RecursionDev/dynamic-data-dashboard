package com.recursiondev.dashboard.dto.request;

import com.recursiondev.dashboard.enums.AggregationType;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MetricRequest {

    private String datasetId;

    @NotBlank(message = "Metric is required")
    private String metric;

    @NotBlank(message = "groupBy is required")
    private String groupBy;

    private AggregationType aggregationType;

    private String metricField;

    private Integer limit;
}
