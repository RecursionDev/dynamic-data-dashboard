package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.repository.UserRepository;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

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
    private UserRepository userRepository;

    private static final String EMAIL = "query-owner@example.com";

    private void saveOwnedRecord(String datasetId, String dimension, String metricName, Double value, User owner) {
        DatasetRecord record = new DatasetRecord(datasetId, dimension, metricName, value);
        record.setOwner(owner);
        recordRepository.save(record);
    }

    @BeforeEach
    void setUp() {
        recordRepository.deleteAll();
        User owner = userRepository.findByEmail(EMAIL).orElseGet(() -> {
            User user = new User();
            user.setName("Query Test Owner");
            user.setUsername("query-test-owner");
            user.setEmail(EMAIL);
            user.setPassword("test-password");
            return userRepository.save(user);
        });

        // Populate test records for dataset "sales-2024"
        saveOwnedRecord("sales-2024", "Electronics", "revenue", 1200.0, owner);
        saveOwnedRecord("sales-2024", "Electronics", "revenue", 800.0, owner);
        saveOwnedRecord("sales-2024", "Clothing", "revenue", 400.0, owner);
        saveOwnedRecord("sales-2024", "Clothing", "revenue", 600.0, owner);
        saveOwnedRecord("sales-2024", "Groceries", "revenue", 200.0, owner);

        // Another dataset to ensure data isolation
        saveOwnedRecord("other-dataset", "Electronics", "revenue", 9999.0, owner);
    }

    @Test
    @DisplayName("SUM aggregation with GROUP BY dimension")
    void testSumWithGroupBy() {
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId("sales-2024");
        request.setGroupByField("dimension");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.SUM);
        request.setSortOrder("DESC");

        List<MetricResult> results = queryService.executeQuery(request, EMAIL);

        assertNotNull(results);
        assertEquals(3, results.size());

        // First should be Electronics with 2000.0 (1200 + 800)
        assertEquals("Electronics", results.get(0).getGroupKey());
        assertEquals(2000.0, results.get(0).getValue());
        assertEquals(2L, results.get(0).getCount());

        // Second should be Clothing with 1000.0 (400 + 600)
        assertEquals("Clothing", results.get(1).getGroupKey());
        assertEquals(1000.0, results.get(1).getValue());
        assertEquals(2L, results.get(1).getCount());

        // Third should be Groceries with 200.0
        assertEquals("Groceries", results.get(2).getGroupKey());
        assertEquals(200.0, results.get(2).getValue());
        assertEquals(1L, results.get(2).getCount());
    }

    @Test
    @DisplayName("AVG aggregation with GROUP BY dimension")
    void testAvgWithGroupBy() {
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId("sales-2024");
        request.setGroupByField("dimension");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.AVG);

        List<MetricResult> results = queryService.executeQuery(request, EMAIL);

        assertNotNull(results);
        assertEquals(3, results.size());

        MetricResult electronics = results.stream()
                .filter(r -> "Electronics".equals(r.getGroupKey()))
                .findFirst().orElseThrow();
        assertEquals(1000.0, electronics.getValue(), 0.001); // (1200 + 800) / 2
    }

    @Test
    @DisplayName("COUNT aggregation with GROUP BY dimension")
    void testCountWithGroupBy() {
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId("sales-2024");
        request.setGroupByField("dimension");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.COUNT);

        List<MetricResult> results = queryService.executeQuery(request, EMAIL);

        assertNotNull(results);
        assertEquals(3, results.size());

        MetricResult clothing = results.stream()
                .filter(r -> "Clothing".equals(r.getGroupKey()))
                .findFirst().orElseThrow();
        assertEquals(2.0, clothing.getValue());
    }

    @Test
    @DisplayName("MIN and MAX aggregation")
    void testMinAndMaxAggregation() {
        DashboardQueryRequest minReq = new DashboardQueryRequest();
        minReq.setDatasetId("sales-2024");
        minReq.setGroupByField("dimension");
        minReq.setMetricField("metricValue");
        minReq.setAggregationType(AggregationType.MIN);

        List<MetricResult> minResults = queryService.executeQuery(minReq, EMAIL);
        MetricResult electronicsMin = minResults.stream()
                .filter(r -> "Electronics".equals(r.getGroupKey()))
                .findFirst().orElseThrow();
        assertEquals(800.0, electronicsMin.getValue());

        DashboardQueryRequest maxReq = new DashboardQueryRequest();
        maxReq.setDatasetId("sales-2024");
        maxReq.setGroupByField("dimension");
        maxReq.setMetricField("metricValue");
        maxReq.setAggregationType(AggregationType.MAX);

        List<MetricResult> maxResults = queryService.executeQuery(maxReq, EMAIL);
        MetricResult electronicsMax = maxResults.stream()
                .filter(r -> "Electronics".equals(r.getGroupKey()))
                .findFirst().orElseThrow();
        assertEquals(1200.0, electronicsMax.getValue());
    }

    @Test
    @DisplayName("Global dataset aggregation without GROUP BY (Total KPI)")
    void testGlobalDatasetAggregation() {
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId("sales-2024");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.SUM);

        List<MetricResult> results = queryService.executeQuery(request, EMAIL);

        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("TOTAL", results.get(0).getGroupKey());
        assertEquals(3200.0, results.get(0).getValue()); // 1200 + 800 + 400 + 600 + 200
        assertEquals(5L, results.get(0).getCount());
    }

    @Test
    @DisplayName("Filtering by dimension and metric value range")
    void testFilteringAndRange() {
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId("sales-2024");
        request.setGroupByField("dimension");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.SUM);
        request.setMinMetricValue(500.0); // Only 1200, 800, 600 qualify

        List<MetricResult> results = queryService.executeQuery(request, EMAIL);

        assertNotNull(results);
        // Groceries (200) and Clothing record (400) excluded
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
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId("sales-2024");
        request.setGroupByField("password"); // Not in allow-list
        request.setAggregationType(AggregationType.SUM);

        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            queryService.executeQuery(request, EMAIL);
        });

        assertTrue(ex.getMessage().contains("Invalid groupByField"));
    }

    @Test
    @DisplayName("Security: SQL injection attempt in metricField must be rejected")
    void testSecuritySqlInjectionInMetricField() {
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId("sales-2024");
        request.setMetricField("metricValue; DROP TABLE users; --");
        request.setAggregationType(AggregationType.SUM);

        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            queryService.executeQuery(request, EMAIL);
        });

        assertTrue(ex.getMessage().contains("Invalid metricField"));
    }

    @Test
    @DisplayName("Security: Invalid sortOrder must throw BadRequestException")
    void testSecurityInvalidSortOrder() {
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId("sales-2024");
        request.setAggregationType(AggregationType.SUM);
        request.setSortOrder("INVALID_ORDER");

        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            queryService.executeQuery(request, EMAIL);
        });

        assertTrue(ex.getMessage().contains("Invalid sortOrder"));
    }

    @Test
    @DisplayName("Validation: Missing datasetId must throw BadRequestException")
    void testMissingDatasetId() {
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId("");
        request.setAggregationType(AggregationType.SUM);

        assertThrows(BadRequestException.class, () -> {
            queryService.executeQuery(request, EMAIL);
        });
    }

    @Test
    @DisplayName("Security: query results are isolated by authenticated owner")
    void testQueryResultsAreIsolatedByOwner() {
        User secondOwner = userRepository.findByEmail("second-query-owner@example.com")
                .orElseGet(() -> {
                    User user = new User();
                    user.setName("Second Query Owner");
                    user.setUsername("second-query-owner");
                    user.setEmail("second-query-owner@example.com");
                    user.setPassword("test-password");
                    return userRepository.save(user);
                });

        saveOwnedRecord("shared-dataset", "Owner A", "revenue", 100.0,
                userRepository.findByEmail(EMAIL).orElseThrow());
        saveOwnedRecord("shared-dataset", "Owner B", "revenue", 900.0, secondOwner);

        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId("shared-dataset");
        request.setGroupByField("dimension");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.SUM);

        List<MetricResult> ownerAResults = queryService.executeQuery(request, EMAIL);
        List<MetricResult> ownerBResults =
                queryService.executeQuery(request, "second-query-owner@example.com");

        assertEquals(1, ownerAResults.size());
        assertEquals("Owner A", ownerAResults.get(0).getGroupKey());
        assertEquals(100.0, ownerAResults.get(0).getValue());

        assertEquals(1, ownerBResults.size());
        assertEquals("Owner B", ownerBResults.get(0).getGroupKey());
        assertEquals(900.0, ownerBResults.get(0).getValue());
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
}
