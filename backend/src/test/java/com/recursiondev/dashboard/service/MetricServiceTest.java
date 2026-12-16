package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.enums.AggregationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MetricServiceTest {

    private static final String EMAIL = "owner@example.com";

    @Mock
    private DashboardQueryService queryService;

    @InjectMocks
    private MetricService metricService;

    @Test
    @DisplayName("computeKpi passes authenticated owner to query service")
    void testComputeKpi() {
        when(queryService.executeQuery(any(DashboardQueryRequest.class), eq(EMAIL)))
                .thenReturn(List.of(new MetricResult("TOTAL", 5000.0, 10L)));

        MetricResult result = metricService.computeKpi(
                "sales-dataset", "metricValue", AggregationType.SUM, EMAIL);

        assertNotNull(result);
        assertEquals("TOTAL", result.getGroupKey());
        assertEquals(5000.0, result.getValue());
        assertEquals(10L, result.getCount());
        verify(queryService).executeQuery(any(DashboardQueryRequest.class), eq(EMAIL));
    }

    @Test
    @DisplayName("getSummaryMetrics computes all five aggregation types for the owner")
    void testGetSummaryMetrics() {
        when(queryService.executeQuery(any(DashboardQueryRequest.class), eq(EMAIL)))
                .thenReturn(List.of(new MetricResult("TOTAL", 100.0, 5L)));

        Map<String, Double> summary =
                metricService.getSummaryMetrics("sales-dataset", "metricValue", EMAIL);

        assertNotNull(summary);
        assertEquals(5, summary.size());
        assertTrue(summary.containsKey("SUM"));
        assertTrue(summary.containsKey("COUNT"));
        assertTrue(summary.containsKey("AVG"));
        assertTrue(summary.containsKey("MIN"));
        assertTrue(summary.containsKey("MAX"));
        verify(queryService, times(5))
                .executeQuery(any(DashboardQueryRequest.class), eq(EMAIL));
    }

    @Test
    @DisplayName("computeChartData passes authenticated owner to query service")
    void testComputeChartData() {
        when(queryService.executeQuery(any(DashboardQueryRequest.class), eq(EMAIL)))
                .thenReturn(List.of(
                        new MetricResult("Electronics", 2000.0, 2L),
                        new MetricResult("Clothing", 1000.0, 2L)
                ));

        List<MetricResult> results = metricService.computeChartData(
                "sales-dataset", "dimension", "metricValue", AggregationType.SUM, EMAIL);

        assertEquals(2, results.size());
        assertEquals("Electronics", results.get(0).getGroupKey());
        verify(queryService).executeQuery(any(DashboardQueryRequest.class), eq(EMAIL));
    }
}
