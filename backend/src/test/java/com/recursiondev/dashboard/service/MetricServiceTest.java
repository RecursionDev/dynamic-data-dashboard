package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.enums.AggregationType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MetricServiceTest {

    @Mock
    private DashboardQueryService queryService;

    @InjectMocks
    private MetricService metricService;

    private DashboardQueryRequest request;

    @BeforeEach
    void setUp() {

        request = new DashboardQueryRequest();

        request.setWorkspaceId(1L);
        request.setDatasetId("sales2026");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.SUM);
    }

    // Test 1: Generate metric

    @Test
    void testGenerateMetric() {

        when(queryService.executeQuery(request))
                .thenReturn(List.of(
                        new MetricResult(
                                "TOTAL", 100000.0, 3L)
                ));

        List<MetricResult> results =
                metricService.generateMetric(request);

        assertEquals(1, results.size());

        assertEquals(
                100000.0,
                results.get(0).getValue(),
                0.001
        );

        verify(queryService).executeQuery(request);
    }

    // Test 2: Compute KPI

    @Test
    void testComputeKpi() {

        when(queryService.executeQuery(
                any(DashboardQueryRequest.class)))
                .thenReturn(List.of(
                        new MetricResult(
                                "TOTAL", 50000.0, 2L)
                ));

        MetricResult result = metricService.computeKpi(
                1L,
                "sales2026",
                "metricValue",
                AggregationType.SUM
        );

        assertEquals(
                50000.0,
                result.getValue(),
                0.001
        );

        ArgumentCaptor<DashboardQueryRequest> captor =
                ArgumentCaptor.forClass(
                        DashboardQueryRequest.class);

        verify(queryService)
                .executeQuery(captor.capture());

        assertEquals(
                1L,
                captor.getValue().getWorkspaceId()
        );
    }

    // Test 3: Empty KPI result

    @Test
    void testEmptyKpi() {

        when(queryService.executeQuery(
                any(DashboardQueryRequest.class)))
                .thenReturn(List.of());

        MetricResult result = metricService.computeKpi(
                1L,
                "sales2026",
                "metricValue",
                AggregationType.SUM
        );

        assertEquals(
                0.0,
                result.getValue(),
                0.001
        );
    }

    // Test 4: Summary metrics

    @Test
    void testSummaryMetrics() {

        when(queryService.executeQuery(
                any(DashboardQueryRequest.class)))
                .thenAnswer(invocation -> {

                    DashboardQueryRequest query =
                            invocation.getArgument(0);

                    double value = switch (
                            query.getAggregationType()) {

                        case SUM -> 100000.0;
                        case COUNT -> 4.0;
                        case AVG -> 25000.0;
                        case MIN -> 10000.0;
                        case MAX -> 40000.0;
                    };

                    return List.of(
                            new MetricResult(
                                    "TOTAL", value, 4L)
                    );
                });

        Map<String, Double> summary =
                metricService.getSummaryMetrics(
                        1L,
                        "sales2026",
                        "metricValue"
                );

        assertEquals(5, summary.size());

        assertEquals(
                100000.0, summary.get("SUM"), 0.001);

        assertEquals(
                4.0, summary.get("COUNT"), 0.001);

        assertEquals(
                25000.0, summary.get("AVG"), 0.001);

        assertEquals(
                10000.0, summary.get("MIN"), 0.001);

        assertEquals(
                40000.0, summary.get("MAX"), 0.001);

        verify(queryService, times(5))
                .executeQuery(any(DashboardQueryRequest.class));
    }

    // Test 5: Chart data

    @Test
    void testChartData() {

        when(queryService.executeQuery(
                any(DashboardQueryRequest.class)))
                .thenReturn(List.of(
                        new MetricResult(
                                "North", 70000.0, 2L),

                        new MetricResult(
                                "South", 30000.0, 1L)
                ));

        List<MetricResult> results =
                metricService.computeChartData(
                        1L,
                        "sales2026",
                        "dimension",
                        "metricValue",
                        AggregationType.SUM
                );

        assertEquals(2, results.size());

        assertEquals(
                "North",
                results.get(0).getGroupKey()
        );
    }

    // Test 6: Unauthorized metric access

    @Test
    void testUnauthorizedMetricAccess() {

        when(queryService.executeQuery(request))
                .thenThrow(
                        new AccessDeniedException(
                                "Access denied")
                );

        assertThrows(
                AccessDeniedException.class,
                () -> metricService.generateMetric(request)
        );
    }
}
