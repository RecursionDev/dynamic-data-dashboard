package com.recursiondev.dashboard.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.interceptor.SimpleKey;

import static org.junit.jupiter.api.Assertions.*;

class CacheConfigTest {

    private CacheManager cacheManager;

    @BeforeEach
    void setUp() {

        CacheConfig config = new CacheConfig();

        cacheManager = config.cacheManager();
    }

    // Test 1: Caffeine cache manager

    @Test
    void testCacheManagerType() {

        assertInstanceOf(
                CaffeineCacheManager.class,
                cacheManager
        );
    }

    // Test 2: Required cache names

    @Test
    void testRequiredCaches() {

        assertNotNull(
                cacheManager.getCache(
                        CacheConfig.QUERY_CACHE)
        );

        assertNotNull(
                cacheManager.getCache(
                        CacheConfig.METRIC_CACHE)
        );

        assertNotNull(
                cacheManager.getCache(
                        CacheConfig.ALLOWED_FIELDS_CACHE)
        );
    }

    // Test 3: Store and retrieve cache data

    @Test
    void testCachePutAndGet() {

        Cache cache = cacheManager.getCache(
                CacheConfig.QUERY_CACHE);

        assertNotNull(cache);

        cache.put("sales2026", 50000.0);

        assertEquals(
                50000.0,
                cache.get("sales2026", Double.class)
        );
    }

    // Test 4: Cache eviction

    @Test
    void testCacheEviction() {

        Cache cache = cacheManager.getCache(
                CacheConfig.QUERY_CACHE);

        assertNotNull(cache);

        cache.put("sales2026", 50000.0);

        cache.evict("sales2026");

        assertNull(cache.get("sales2026"));
    }

    // Test 5: Clear cache

    @Test
    void testClearCache() {

        Cache cache = cacheManager.getCache(
                CacheConfig.QUERY_CACHE);

        assertNotNull(cache);

        cache.put("key1", 100.0);
        cache.put("key2", 200.0);

        cache.clear();

        assertNull(cache.get("key1"));
        assertNull(cache.get("key2"));
    }

    // Test 6: Workspace-specific cache keys

    @Test
    void testWorkspaceCacheIsolation() {

        Cache cache = cacheManager.getCache(
                CacheConfig.QUERY_CACHE);

        assertNotNull(cache);

        SimpleKey workspaceOne =
                new SimpleKey(1L, "sales2026");

        SimpleKey workspaceTwo =
                new SimpleKey(2L, "sales2026");

        cache.put(workspaceOne, 50000.0);
        cache.put(workspaceTwo, 90000.0);

        assertEquals(
                50000.0,
                cache.get(workspaceOne, Double.class)
        );

        assertEquals(
                90000.0,
                cache.get(workspaceTwo, Double.class)
        );
    }
}