package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.config.CacheConfig;
import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.exception.BadRequestException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.interceptor.SimpleKey;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional(readOnly = true)
public class DashboardQueryService {

    public static final Set<String> ALLOWED_GROUP_FIELDS =
            Set.of(
                    "dimension",
                    "metricName",
                    "secondaryDimension",
                    "datasetId"
            );

    public static final Set<String> ALLOWED_METRIC_FIELDS =
            Set.of("metricValue", "id");

    public static final Set<String> ALLOWED_FILTER_FIELDS =
            Set.of(
                    "dimension",
                    "metricName",
                    "secondaryDimension",
                    "datasetId"
            );

    private final EntityManager entityManager;
    private final AccessService accessService;
    private final CacheManager cacheManager;

    public DashboardQueryService(
            EntityManager entityManager,
            AccessService accessService,
            CacheManager cacheManager) {

        this.entityManager = entityManager;
        this.accessService = accessService;
        this.cacheManager = cacheManager;
    }

    // Authorize request before accessing cache

    public List<MetricResult> executeQuery(
            DashboardQueryRequest request) {

        validateRequest(request);

        accessService.verifyWorkspaceAccess(
                request.getWorkspaceId());

        SimpleKey cacheKey = new SimpleKey(
                request.getWorkspaceId(),
                request.getDatasetId(),
                request.getGroupByField(),
                request.getMetricField(),
                request.getAggregationType(),
                request.getFilterField(),
                request.getFilterValue(),
                request.getMinMetricValue(),
                request.getMaxMetricValue(),
                request.getSortOrder(),
                request.getLimit()
        );

        Cache cache = cacheManager.getCache(
                CacheConfig.QUERY_CACHE);

        if (cache == null) {
            return executeDatabaseQuery(request);
        }

        List<MetricResult> results = cache.get(
                cacheKey,
                () -> executeDatabaseQuery(request)
        );

        // Return copies to protect cached results

        return results.stream()
                .map(result -> new MetricResult(
                        result.getGroupKey(),
                        result.getValue(),
                        result.getCount()
                ))
                .toList();
    }

    // Execute dynamic Criteria API query

    private List<MetricResult> executeDatabaseQuery(
            DashboardQueryRequest request) {

        CriteriaBuilder cb =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<Object[]> cq =
                cb.createQuery(Object[].class);

        Root<DatasetRecord> root =
                cq.from(DatasetRecord.class);

        List<Predicate> predicates = new ArrayList<>();

        // Mandatory workspace isolation

        predicates.add(
                cb.equal(
                        root.get("workspace").get("id"),
                        request.getWorkspaceId()
                )
        );

        // Dataset filtering

        predicates.add(
                cb.equal(
                        root.get("datasetId"),
                        request.getDatasetId()
                )
        );

        // Optional dynamic filtering

        if (hasText(request.getFilterField())
                && request.getFilterValue() != null) {

            predicates.add(
                    cb.equal(
                            root.get(request.getFilterField()),
                            request.getFilterValue()
                    )
            );
        }

        String metricField =
                hasText(request.getMetricField())
                        ? request.getMetricField()
                        : "metricValue";

        // Numeric metric expression

        Expression<Double> numericMetric =
                root.get(metricField).as(Double.class);

        // Minimum value filter

        if (request.getMinMetricValue() != null) {

            predicates.add(
                    cb.ge(
                            numericMetric,
                            request.getMinMetricValue()
                    )
            );
        }

        // Maximum value filter

        if (request.getMaxMetricValue() != null) {

            predicates.add(
                    cb.le(
                            numericMetric,
                            request.getMaxMetricValue()
                    )
            );
        }

        cq.where(
                cb.and(predicates.toArray(new Predicate[0]))
        );

        // Build aggregation

        Expression<? extends Number> aggregation =
                buildAggregationExpression(
                        cb,
                        root,
                        request.getAggregationType(),
                        metricField
                );

        // Dynamic GROUP BY

        if (hasText(request.getGroupByField())) {

            Path<String> groupPath =
                    root.get(request.getGroupByField());

            cq.multiselect(
                    groupPath,
                    aggregation,
                    cb.count(root)
            );

            cq.groupBy(groupPath);

            // Dynamic sorting

            if ("ASC".equalsIgnoreCase(
                    request.getSortOrder())) {

                cq.orderBy(
                        cb.asc(aggregation),
                        cb.asc(groupPath)
                );

            } else {

                cq.orderBy(
                        cb.desc(aggregation),
                        cb.asc(groupPath)
                );
            }

        } else {

            // KPI / total aggregation

            cq.multiselect(
                    cb.literal("TOTAL"),
                    aggregation,
                    cb.count(root)
            );
        }

        TypedQuery<Object[]> query =
                entityManager.createQuery(cq);

        // Limit results

        query.setMaxResults(
                request.getLimit() != null
                        ? request.getLimit()
                        : 1000
        );

        List<Object[]> rows = query.getResultList();

        List<MetricResult> results = new ArrayList<>();

        for (Object[] row : rows) {

            String groupKey =
                    row[0] != null
                            ? row[0].toString()
                            : "UNKNOWN";

            double value =
                    row[1] instanceof Number number
                            ? number.doubleValue()
                            : 0.0;

            long count =
                    row[2] instanceof Number number
                            ? number.longValue()
                            : 0L;

            results.add(
                    new MetricResult(
                            groupKey,
                            value,
                            count
                    )
            );
        }

        return results;
    }

    // SUM, COUNT, AVG, MIN and MAX

    private Expression<? extends Number>
    buildAggregationExpression(
            CriteriaBuilder cb,
            Root<DatasetRecord> root,
            AggregationType aggregationType,
            String metricField) {

        Path<Number> metric = root.get(metricField);

        return switch (aggregationType) {

            case SUM -> cb.sum(metric);

            case COUNT -> cb.count(metric);

            case AVG -> cb.avg(metric);

            case MIN -> cb.min(metric);

            case MAX -> cb.max(metric);
        };
    }

    // Strict query validation

    public void validateRequest(
            DashboardQueryRequest request) {

        if (request == null) {
            throw new BadRequestException(
                    "Query request is required");
        }

        if (request.getWorkspaceId() == null
                || request.getWorkspaceId() <= 0) {

            throw new BadRequestException(
                    "Valid workspaceId is required");
        }

        if (!hasText(request.getDatasetId())
                || request.getDatasetId().length() > 100) {

            throw new BadRequestException(
                    "Valid datasetId is required");
        }

        if (request.getAggregationType() == null) {

            throw new BadRequestException(
                    "Aggregation type is required");
        }

        // Validate GROUP BY field

        if (hasText(request.getGroupByField())
                && !ALLOWED_GROUP_FIELDS.contains(
                request.getGroupByField())) {

            throw new BadRequestException(
                    "Invalid groupByField. Allowed: "
                            + ALLOWED_GROUP_FIELDS);
        }

        // Validate metric field

        if (hasText(request.getMetricField())
                && !ALLOWED_METRIC_FIELDS.contains(
                request.getMetricField())) {

            throw new BadRequestException(
                    "Invalid metricField. Allowed: "
                            + ALLOWED_METRIC_FIELDS);
        }

        // Validate filter field

        if (hasText(request.getFilterField())
                && !ALLOWED_FILTER_FIELDS.contains(
                request.getFilterField())) {

            throw new BadRequestException(
                    "Invalid filterField. Allowed: "
                            + ALLOWED_FILTER_FIELDS);
        }

        if (hasText(request.getFilterField())
                != (request.getFilterValue() != null)) {

            throw new BadRequestException(
                    "filterField and filterValue "
                            + "must be provided together");
        }

        // Validate sorting

        if (hasText(request.getSortOrder())
                && !"ASC".equalsIgnoreCase(
                request.getSortOrder())
                && !"DESC".equalsIgnoreCase(
                request.getSortOrder())) {

            throw new BadRequestException(
                    "Sort order must be ASC or DESC");
        }

        // Validate minimum and maximum

        Double min = request.getMinMetricValue();
        Double max = request.getMaxMetricValue();

        if ((min != null && !Double.isFinite(min))
                || (max != null && !Double.isFinite(max))) {

            throw new BadRequestException(
                    "Metric range must contain finite values");
        }

        if (min != null && max != null && min > max) {

            throw new BadRequestException(
                    "Minimum value cannot exceed maximum");
        }

        // Validate result limit

        if (request.getLimit() != null
                && (request.getLimit() < 1
                || request.getLimit() > 1000)) {

            throw new BadRequestException(
                    "Limit must be between 1 and 1000");
        }
        if(request.getMinMetricValue() != null &&
                request.getMaxMetricValue() != null &&
                request.getMinMetricValue() > request.getMaxMetricValue()) {
            throw new BadRequestException(
                    "minMetricValue cannot be greater than maxMetricValue");
        }
    }

    private boolean hasText(String value) {

        return value != null && !value.isBlank();
    }

    // Return allowed query fields

    @Cacheable(value = CacheConfig.ALLOWED_FIELDS_CACHE)
    public Map<String, Object> getAllowedFields() {

        Map<String, Object> schema =
                new LinkedHashMap<>();

        schema.put(
                "allowedGroupFields",
                ALLOWED_GROUP_FIELDS);

        schema.put(
                "allowedMetricFields",
                ALLOWED_METRIC_FIELDS);

        schema.put(
                "allowedFilterFields",
                ALLOWED_FILTER_FIELDS);

        schema.put(
                "allowedAggregationTypes",
                Arrays.asList(AggregationType.values()));

        return schema;
    }
}