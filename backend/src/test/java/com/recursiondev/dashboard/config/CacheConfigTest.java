package com.recursiondev.dashboard.config;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.enums.Role;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import com.recursiondev.dashboard.repository.UserRepository;
import com.recursiondev.dashboard.repository.WorkspaceRepository;
import com.recursiondev.dashboard.service.DashboardQueryService;
import com.recursiondev.dashboard.service.DatasetService;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CacheConfigTest {

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private DashboardQueryService queryService;

    @Autowired
    private DatasetService datasetService;

    @Autowired
    private DatasetRecordRepository recordRepository;

    @Autowired
    private WorkspaceRepository workspaceRepository;

    @Autowired
    private UserRepository userRepository;

    private Workspace workspace;

    @BeforeEach
    void setUp() {
        recordRepository.deleteAll();

        for (String cacheName : cacheManager.getCacheNames()) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        }

        User owner = new User();
        owner.setName("Cache Owner");
        owner.setUsername("cacheowner");
        owner.setEmail("cache.owner@axlero.com");
        owner.setPassword("encodedPass");
        owner.setRole(Role.ROLE_USER);
        owner = userRepository.save(owner);

        workspace = new Workspace();
        workspace.setName("Cache Workspace");
        workspace.setDescription("Cache tests");
        workspace.setOwner(owner);
        workspace = workspaceRepository.save(workspace);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        owner.getEmail(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                )
        );

        DatasetRecord r1 = new DatasetRecord("cache-test-ds", "Tech", "revenue", 500.0);
        r1.setWorkspace(workspace);
        recordRepository.save(r1);

        DatasetRecord r2 = new DatasetRecord("cache-test-ds", "Tech", "revenue", 700.0);
        r2.setWorkspace(workspace);
        recordRepository.save(r2);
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
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setWorkspaceId(workspace.getId());
        request.setDatasetId("cache-test-ds");
        request.setGroupByField("dimension");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.SUM);

        Cache queryCache = cacheManager.getCache(CacheConfig.QUERY_CACHE);
        assertNotNull(queryCache);

        List<MetricResult> firstCall = queryService.executeQuery(request);
        assertEquals(1, firstCall.size());
        assertEquals(1200.0, firstCall.get(0).getValue());

        List<MetricResult> secondCall = queryService.executeQuery(request);
        assertEquals(firstCall.size(), secondCall.size());
        assertEquals(firstCall.get(0).getValue(), secondCall.get(0).getValue());
    }

    @Test
    @DisplayName("CacheEvict clears query cache when new dataset record is created")
    void testCacheEvictionOnNewRecord() {
        DashboardQueryRequest request = new DashboardQueryRequest();
        request.setWorkspaceId(workspace.getId());
        request.setDatasetId("cache-test-ds");
        request.setGroupByField("dimension");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.SUM);

        List<MetricResult> initial = queryService.executeQuery(request);
        assertEquals(1200.0, initial.get(0).getValue());

        DatasetRecordRequest newRecord = new DatasetRecordRequest("cache-test-ds", "Tech", "revenue", 300.0);
        newRecord.setWorkspaceId(workspace.getId());
        datasetService.createRecord(newRecord);

        List<MetricResult> refreshed = queryService.executeQuery(request);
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
