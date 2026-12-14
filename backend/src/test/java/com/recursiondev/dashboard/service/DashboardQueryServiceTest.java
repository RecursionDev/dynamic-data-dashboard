package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.enums.Role;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import com.recursiondev.dashboard.repository.UserRepository;
import com.recursiondev.dashboard.repository.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class DashboardQueryServiceTest {

    @Autowired
    private DashboardQueryService queryService;

    @Autowired
    private DatasetRecordRepository recordRepository;

    @Autowired
    private WorkspaceRepository workspaceRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CacheManager cacheManager;

    private Workspace workspace;

    @BeforeEach
    void setUp() {
        recordRepository.deleteAll();
        for (String name : cacheManager.getCacheNames()) {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        }

        User owner = new User();
        owner.setName("Query Owner");
        owner.setUsername("queryowner");
        owner.setEmail("query.owner@axlero.com");
        owner.setPassword("encodedPass");
        owner.setRole(Role.ROLE_USER);
        owner = userRepository.save(owner);

        workspace = new Workspace();
        workspace.setName("Query Workspace");
        workspace.setDescription("Query tests");
        workspace.setOwner(owner);
        workspace = workspaceRepository.save(workspace);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        owner.getEmail(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                )
        );

        saveRecord("sales-2024", "Electronics", "revenue", 1200.0, null);
        saveRecord("sales-2024", "Electronics", "revenue", 800.0, null);
        saveRecord("sales-2024", "Clothing", "revenue", 400.0, null);
        saveRecord("sales-2024", "Clothing", "revenue", 600.0, null);
        saveRecord("sales-2024", "Groceries", "revenue", 200.0, null);
        saveRecord("other-dataset", "Electronics", "revenue", 9999.0, null);
    }

    private void saveRecord(String datasetId, String dim, String metricName, double val, LocalDateTime date) {
        DatasetRecord record = new DatasetRecord(null, datasetId, dim, metricName, val, null, date);
        record.setWorkspace(workspace);
        recordRepository.save(record);
    }

    private DashboardQueryRequest baseRequest(String datasetId, String groupBy, AggregationType agg) {
        DashboardQueryRequest req = new DashboardQueryRequest();
        req.setWorkspaceId(workspace.getId());
        req.setDatasetId(datasetId);
        req.setGroupByField(groupBy);
        req.setMetricField("metricValue");
        req.setAggregationType(agg);
        return req;
    }

    @Test
    @DisplayName("SUM aggregation with GROUP BY dimension")
    void testSumWithGroupBy() {
        DashboardQueryRequest request = baseRequest("sales-2024", "dimension", AggregationType.SUM);
        request.setSortOrder("DESC");

        List<MetricResult> results = queryService.executeQuery(request);

        assertEquals(3, results.size());
        assertEquals("Electronics", results.get(0).getGroupKey());
        assertEquals(2000.0, results.get(0).getValue());
        assertEquals(2L, results.get(0).getCount());
        assertEquals("Clothing", results.get(1).getGroupKey());
        assertEquals(1000.0, results.get(1).getValue());
        assertEquals("Groceries", results.get(2).getGroupKey());
        assertEquals(200.0, results.get(2).getValue());
    }

    @Test
    @DisplayName("AVG aggregation with GROUP BY dimension")
    void testAvgWithGroupBy() {
        DashboardQueryRequest request = baseRequest("sales-2024", "dimension", AggregationType.AVG);

        List<MetricResult> results = queryService.executeQuery(request);

        assertEquals(3, results.size());
        MetricResult electronics = results.stream()
                .filter(r -> "Electronics".equals(r.getGroupKey()))
                .findFirst().orElseThrow();
        assertEquals(1000.0, electronics.getValue(), 0.001);
    }

    @Test
    @DisplayName("COUNT aggregation with GROUP BY dimension")
    void testCountWithGroupBy() {
        DashboardQueryRequest request = baseRequest("sales-2024", "dimension", AggregationType.COUNT);

        List<MetricResult> results = queryService.executeQuery(request);

        assertEquals(3, results.size());
        MetricResult clothing = results.stream()
                .filter(r -> "Clothing".equals(r.getGroupKey()))
                .findFirst().orElseThrow();
        assertEquals(2.0, clothing.getValue());
    }

    @Test
    @DisplayName("MIN and MAX aggregation")
    void testMinAndMaxAggregation() {
        List<MetricResult> minResults = queryService.executeQuery(
                baseRequest("sales-2024", "dimension", AggregationType.MIN));
        MetricResult electronicsMin = minResults.stream()
                .filter(r -> "Electronics".equals(r.getGroupKey()))
                .findFirst().orElseThrow();
        assertEquals(800.0, electronicsMin.getValue());

        List<MetricResult> maxResults = queryService.executeQuery(
                baseRequest("sales-2024", "dimension", AggregationType.MAX));
        MetricResult electronicsMax = maxResults.stream()
                .filter(r -> "Electronics".equals(r.getGroupKey()))
                .findFirst().orElseThrow();
        assertEquals(1200.0, electronicsMax.getValue());
    }

    @Test
    @DisplayName("Global dataset aggregation without GROUP BY (Total KPI)")
    void testGlobalDatasetAggregation() {
        DashboardQueryRequest request = baseRequest("sales-2024", null, AggregationType.SUM);

        List<MetricResult> results = queryService.executeQuery(request);

        assertEquals(1, results.size());
        assertEquals("TOTAL", results.get(0).getGroupKey());
        assertEquals(3200.0, results.get(0).getValue());
        assertEquals(5L, results.get(0).getCount());
    }

    @Test
    @DisplayName("Filtering by dimension and metric value range")
    void testFilteringAndRange() {
        DashboardQueryRequest request = baseRequest("sales-2024", "dimension", AggregationType.SUM);
        request.setMinMetricValue(500.0);

        List<MetricResult> results = queryService.executeQuery(request);

        assertEquals(2, results.size());
        MetricResult clothing = results.stream()
                .filter(r -> "Clothing".equals(r.getGroupKey()))
                .findFirst().orElseThrow();
        assertEquals(600.0, clothing.getValue());
        assertEquals(1L, clothing.getCount());
    }

    @Test
    @DisplayName("Security: Invalid groupByField must throw BadRequestException")
    void testSecurityDisallowedGroupByField() {
        DashboardQueryRequest request = baseRequest("sales-2024", "password", AggregationType.SUM);

        BadRequestException ex = assertThrows(BadRequestException.class, () -> queryService.executeQuery(request));
        assertTrue(ex.getMessage().contains("Invalid groupByField"));
    }

    @Test
    @DisplayName("Security: SQL injection attempt in metricField must be rejected")
    void testSecuritySqlInjectionInMetricField() {
        DashboardQueryRequest request = baseRequest("sales-2024", "dimension", AggregationType.SUM);
        request.setMetricField("metricValue; DROP TABLE users; --");

        BadRequestException ex = assertThrows(BadRequestException.class, () -> queryService.executeQuery(request));
        assertTrue(ex.getMessage().contains("Invalid metricField"));
    }

    @Test
    @DisplayName("Security: Invalid sortOrder must throw BadRequestException")
    void testSecurityInvalidSortOrder() {
        DashboardQueryRequest request = baseRequest("sales-2024", null, AggregationType.SUM);
        request.setSortOrder("INVALID_ORDER");

        BadRequestException ex = assertThrows(BadRequestException.class, () -> queryService.executeQuery(request));
        assertTrue(ex.getMessage().contains("Sort order must be ASC or DESC"));
    }

    @Test
    @DisplayName("Validation: Missing datasetId must throw BadRequestException")
    void testMissingDatasetId() {
        DashboardQueryRequest request = baseRequest("", null, AggregationType.SUM);

        assertThrows(BadRequestException.class, () -> queryService.executeQuery(request));
    }

    @Test
    @DisplayName("Retrieve allowed fields schema")
    void testGetAllowedFields() {
        Map<String, Object> schema = queryService.getAllowedFields();
        assertNotNull(schema);
        assertTrue(schema.containsKey("allowedGroupFields"));
        assertTrue(schema.containsKey("allowedMetricFields"));
        assertTrue(schema.containsKey("allowedAggregationTypes"));
    }

    @Test
    @DisplayName("Date-range filtering includes only records within startDate and endDate")
    void testDateRangeFiltering() {
        saveRecord("dated-ds", "Jan", "revenue", 100.0, LocalDateTime.of(2026, 1, 15, 10, 0));
        saveRecord("dated-ds", "Feb", "revenue", 250.0, LocalDateTime.of(2026, 2, 15, 10, 0));
        saveRecord("dated-ds", "Mar", "revenue", 500.0, LocalDateTime.of(2026, 3, 15, 10, 0));

        DashboardQueryRequest request = baseRequest("dated-ds", "dimension", AggregationType.SUM);
        request.setStartDate(LocalDateTime.of(2026, 2, 1, 0, 0));
        request.setEndDate(LocalDateTime.of(2026, 2, 28, 23, 59));

        List<MetricResult> results = queryService.executeQuery(request);

        assertEquals(1, results.size());
        assertEquals("Feb", results.get(0).getGroupKey());
        assertEquals(250.0, results.get(0).getValue());
    }

    @Test
    @DisplayName("Validation: startDate after endDate or minMetricValue greater than maxMetricValue rejected")
    void testInvalidRangeBoundsRejected() {
        DashboardQueryRequest badDates = baseRequest("sales-2024", null, AggregationType.SUM);
        badDates.setStartDate(LocalDateTime.of(2026, 5, 1, 0, 0));
        badDates.setEndDate(LocalDateTime.of(2026, 4, 1, 0, 0));
        assertThrows(BadRequestException.class, () -> queryService.executeQuery(badDates));

        DashboardQueryRequest badMetrics = baseRequest("sales-2024", null, AggregationType.SUM);
        badMetrics.setMinMetricValue(500.0);
        badMetrics.setMaxMetricValue(100.0);
        assertThrows(BadRequestException.class, () -> queryService.executeQuery(badMetrics));
    }
}
