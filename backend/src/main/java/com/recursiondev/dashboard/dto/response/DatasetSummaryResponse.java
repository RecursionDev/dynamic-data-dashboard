package com.recursiondev.dashboard.dto.response;

public record DatasetSummaryResponse(
        String datasetId,
        long recordCount,
        double totalValue
) {}
