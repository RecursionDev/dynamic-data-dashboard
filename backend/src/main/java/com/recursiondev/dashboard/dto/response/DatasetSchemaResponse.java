package com.recursiondev.dashboard.dto.response;

import java.util.List;

public record DatasetSchemaResponse(
        String datasetId,
        long recordCount,
        List<String> dimensions,
        List<String> metricNames,
        List<String> secondaryDimensions
) {}
