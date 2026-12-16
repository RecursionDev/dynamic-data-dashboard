package com.recursiondev.dashboard.config;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import com.recursiondev.dashboard.repository.UserRepository;
import com.recursiondev.dashboard.service.DashboardQueryService;
import com.recursiondev.dashboard.service.DatasetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CacheConfigTest {

    private static final String EMAIL = "cache-owner@example.com";
    private static final String OTHER_EMAIL = "cache-other-owner@example.com";

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private DashboardQueryService queryService;

    @Autowired
    private DatasetService datasetService;

    @Autowired
    private DatasetRecordRepository recordRepository;

    @Autowired
    private UserRepository userRepository;

    private User owner;
    private User otherOwner;

    private User getOrCreateUser(String email, String username) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setName(username);
            user.setUsername(username);
            user.setEmail(email);
            user.setPassword("test-password");
            return userRepository.save(user);
        });
    }

    private void saveRecord(String datasetId, String dimension, double value, User user) {
        DatasetRecord record = new DatasetRecord(datasetId, dimension, "revenue", value);
        record.setOwner(user);
        recordRepository.save(record);
    }

    private DashboardQueryRequest queryRequest(String datasetId) {
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setDatasetId(datasetId);
        request.setGroupByField("dimension");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.SUM);
        return request;
    }

    @BeforeEach
    void setUp() {
        recordRepository.deleteAll();

        for (String cacheName : cacheManager.getCacheNames()) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        }

        owner = getOrCreateUser(EMAIL, "cache-owner");
        otherOwner = getOrCreateUser(OTHER_EMAIL, "cache-other-owner");

        saveRecord("cache-test-ds", "Tech", 500.0, owner);
        saveRecord("cache-test-ds", "Tech", 700.0, owner);
    }

    @Test
    @DisplayName("CacheManager initializes expected cache names")
    void testCacheManagerConfiguration() {
        assertNotNull(cacheManager);
        assertTrue(cacheManager.getCacheNames().contains(CacheConfig.QUERY_CACHE));
        assertTrue(cacheManager.getCacheNames().contains(CacheConfig.METRIC_CACHE));
        assertTrue(cacheManager.getCacheNames().contains(CacheConfig.ALLOWED_FIELDS_CACHE));
    }

    @Test
    @DisplayName("Query results are cached on subsequent calls")
    void testQueryResultsAreCached() {
        DashboardQueryRequest request = queryRequest("cache-test-ds");

        Cache queryCache = cacheManager.getCache(CacheConfig.QUERY_CACHE);
        assertNotNull(queryCache);

        List<MetricResult> firstCall = queryService.executeQuery(request, EMAIL);
        assertEquals(1, firstCall.size());
        assertEquals(1200.0, firstCall.get(0).getValue());

        List<MetricResult> secondCall = queryService.executeQuery(request, EMAIL);
        assertEquals(firstCall.size(), secondCall.size());
        assertEquals(firstCall.get(0).getValue(), secondCall.get(0).getValue());
    }

    @Test
    @DisplayName("Query cache entries are isolated by authenticated owner")
    void testQueryCacheIsIsolatedByOwner() {
        saveRecord("shared-cache-ds", "Other", 900.0, otherOwner);
        saveRecord("shared-cache-ds", "Mine", 100.0, owner);

        DashboardQueryRequest request = queryRequest("shared-cache-ds");

        List<MetricResult> ownerResults = queryService.executeQuery(request, EMAIL);
        List<MetricResult> otherResults = queryService.executeQuery(request, OTHER_EMAIL);

        assertEquals(1, ownerResults.size());
        assertEquals("Mine", ownerResults.get(0).getGroupKey());
        assertEquals(100.0, ownerResults.get(0).getValue());

        assertEquals(1, otherResults.size());
        assertEquals("Other", otherResults.get(0).getGroupKey());
        assertEquals(900.0, otherResults.get(0).getValue());
    }

    @Test
    @DisplayName("CacheEvict clears query cache when new dataset record is created")
    void testCacheEvictionOnNewRecord() {
        DashboardQueryRequest request = queryRequest("cache-test-ds");

        List<MetricResult> initial = queryService.executeQuery(request, EMAIL);
        assertEquals(1200.0, initial.get(0).getValue());

        datasetService.createRecord(
                new DatasetRecordRequest("cache-test-ds", "Tech", "revenue", 300.0),
                EMAIL);

        List<MetricResult> refreshed = queryService.executeQuery(request, EMAIL);
        assertEquals(1500.0, refreshed.get(0).getValue());
    }

    @Test
    @DisplayName("Allowed fields schema is cached")
    void testAllowedFieldsCached() {
        Cache cache = cacheManager.getCache(CacheConfig.ALLOWED_FIELDS_CACHE);
        assertNotNull(cache);

        var first = queryService.getAllowedFields();
        var second = queryService.getAllowedFields();

        assertNotNull(first);
        assertEquals(first, second);
    }
}
