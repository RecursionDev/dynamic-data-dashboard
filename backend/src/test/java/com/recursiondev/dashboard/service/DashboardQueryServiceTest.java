package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.config.CacheConfig;
import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.exception.BadRequestException;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.SimpleKey;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardQueryServiceTest {

    @Mock
    private EntityManager entityManager;

    @Mock
    private AccessService accessService;

    @Mock
    private CacheManager cacheManager;

    @Mock
    private Cache cache;

    @InjectMocks
    private DashboardQueryService queryService;

    private DashboardQueryRequest request;

    @BeforeEach
    void setUp() {

        request = new DashboardQueryRequest();

        request.setWorkspaceId(1L);
        request.setDatasetId("sales2026");
        request.setGroupByField("dimension");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.SUM);
    }

    // Test 1: Valid query

    @Test
    void testValidQuery() {

        assertDoesNotThrow(
                () -> queryService.validateRequest(request)
        );
    }

    // Test 2: Missing workspace

    @Test
    void testMissingWorkspace() {

        request.setWorkspaceId(null);

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 3: Invalid workspace

    @Test
    void testInvalidWorkspace() {

        request.setWorkspaceId(-1L);

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 4: Missing dataset

    @Test
    void testMissingDataset() {

        request.setDatasetId("");

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 5: Invalid grouping field

    @Test
    void testInvalidGroupByField() {

        request.setGroupByField("invalidColumn");

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 6: Invalid metric field

    @Test
    void testInvalidMetricField() {

        request.setMetricField("invalidMetric");

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 7: Missing aggregation

    @Test
    void testMissingAggregation() {

        request.setAggregationType(null);

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 8: Invalid filter field

    @Test
    void testInvalidFilterField() {

        request.setFilterField("invalidField");
        request.setFilterValue("North");

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 9: Missing filter value

    @Test
    void testMissingFilterValue() {

        request.setFilterField("dimension");

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 10: Invalid sorting

    @Test
    void testInvalidSortOrder() {

        request.setSortOrder("INVALID");

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 11: Invalid limit

    @Test
    void testInvalidLimit() {

        request.setLimit(2000);

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 12: Invalid metric range

    @Test
    void testInvalidMetricRange() {

        request.setMinMetricValue(100.0);
        request.setMaxMetricValue(50.0);

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 12b: Invalid date range

    @Test
    void testInvalidDateRange() {

        request.setStartDate(LocalDateTime.of(2026, 5, 1, 0, 0));
        request.setEndDate(LocalDateTime.of(2026, 4, 1, 0, 0));

        assertThrows(
                BadRequestException.class,
                () -> queryService.validateRequest(request)
        );
    }

    // Test 13: All aggregation types

    @Test
    void testAllAggregationTypes() {

        for (AggregationType type
                : AggregationType.values()) {

            request.setAggregationType(type);

            assertDoesNotThrow(
                    () -> queryService.validateRequest(request)
            );
        }
    }

    // Test 14: Unauthorized workspace

    @Test
    void testUnauthorizedWorkspace() {

        doThrow(new AccessDeniedException("Access denied"))
                .when(accessService)
                .verifyWorkspaceAccess(1L);

        assertThrows(
                AccessDeniedException.class,
                () -> queryService.executeQuery(request)
        );

        verifyNoInteractions(entityManager);
        verifyNoInteractions(cacheManager);
    }

    // Test 15: Cached query result

    @Test
    void testCachedQueryResult() {

        when(cacheManager.getCache(CacheConfig.QUERY_CACHE))
                .thenReturn(cache);

        List<MetricResult> cachedResults = List.of(
                new MetricResult("North", 50000.0, 2L)
        );

        when(cache.get(
                any(SimpleKey.class),
                org.mockito.ArgumentMatchers
                        .<Callable<List<MetricResult>>>any()
        )).thenReturn(cachedResults);

        List<MetricResult> results =
                queryService.executeQuery(request);

        assertEquals(1, results.size());

        assertEquals(
                "North",
                results.get(0).getGroupKey()
        );

        assertEquals(
                50000.0,
                results.get(0).getValue(),
                0.001
        );

        verify(accessService)
                .verifyWorkspaceAccess(1L);

        verifyNoInteractions(entityManager);
    }

    // Test 16: Allowed query fields

    @Test
    void testAllowedFields() {

        Map<String, Object> fields =
                queryService.getAllowedFields();

        assertTrue(
                fields.containsKey("allowedGroupFields")
        );

        assertTrue(
                fields.containsKey("allowedMetricFields")
        );

        assertTrue(
                fields.containsKey("allowedFilterFields")
        );

        assertTrue(
                fields.containsKey("allowedAggregationTypes")
        );
    }
}
