package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.enums.AggregationType;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MetricService {

    private final DashboardQueryService queryService;

    public MetricService(
            DashboardQueryService queryService) {

        this.queryService = queryService;
    }

    // Generate dynamic metrics

    public List<MetricResult> generateMetric(
            DashboardQueryRequest request) {

        return queryService.executeQuery(request);
    }

    // Calculate KPI

    public MetricResult computeKpi(
            Long workspaceId,
            String datasetId,
            String metricField,
            AggregationType aggregationType) {

        DashboardQueryRequest request =
                new DashboardQueryRequest();

        request.setWorkspaceId(workspaceId);
        request.setDatasetId(datasetId);
        request.setMetricField(metricField);
        request.setAggregationType(aggregationType);

        List<MetricResult> results =
                queryService.executeQuery(request);

        return results.isEmpty()
                ? new MetricResult("TOTAL", 0.0, 0L)
                : results.get(0);
    }

    // Calculate all summary metrics

    public Map<String, Double> getSummaryMetrics(
            Long workspaceId,
            String datasetId,
            String metricField) {

        Map<String, Double> summary =
                new LinkedHashMap<>();

        for (AggregationType type
                : AggregationType.values()) {

            MetricResult result = computeKpi(
                    workspaceId,
                    datasetId,
                    metricField,
                    type
            );

            summary.put(
                    type.name(),
                    result.getValue()
            );
        }

        return summary;
    }

    // Generate chart data

    public List<MetricResult> computeChartData(
            Long workspaceId,
            String datasetId,
            String groupByField,
            String metricField,
            AggregationType aggregationType) {

        DashboardQueryRequest request =
                new DashboardQueryRequest();

        request.setWorkspaceId(workspaceId);
        request.setDatasetId(datasetId);
        request.setGroupByField(groupByField);
        request.setMetricField(metricField);
        request.setAggregationType(aggregationType);

        return queryService.executeQuery(request);
    }
}