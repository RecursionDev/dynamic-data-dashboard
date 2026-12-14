package com.recursiondev.dashboard.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String QUERY_CACHE = "queryResults";
    public static final String METRIC_CACHE = "metricSummaries";
    public static final String ALLOWED_FIELDS_CACHE = "allowedFields";

    @Bean
    public CacheManager cacheManager() {

        CaffeineCacheManager cacheManager =
                new CaffeineCacheManager(
                        QUERY_CACHE,
                        METRIC_CACHE,
                        ALLOWED_FIELDS_CACHE
                );

        cacheManager.setCaffeine(
                Caffeine.newBuilder()
                        .maximumSize(1000)
                        .expireAfterWrite(5, TimeUnit.MINUTES)
                        .recordStats()
        );

        return cacheManager;
    }
}