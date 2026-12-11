package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.request.WidgetRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.dto.response.WidgetResponse;
import com.recursiondev.dashboard.entity.WidgetConfig;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.WidgetConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class WidgetConfigService {

    private final WidgetConfigRepository widgetRepository;
    private final DashboardQueryService queryService;

    public WidgetConfigService(WidgetConfigRepository widgetRepository, DashboardQueryService queryService) {
        this.widgetRepository = widgetRepository;
        this.queryService = queryService;
    }

    public WidgetResponse createWidget(WidgetRequest request) {
        WidgetConfig entity = toEntity(request);
        WidgetConfig saved = widgetRepository.save(entity);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WidgetResponse> getWidgetsByDashboardId(Long dashboardId) {
        return widgetRepository.findByDashboardId(dashboardId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public WidgetResponse getWidgetById(Long id) {
        WidgetConfig entity = findWidgetOrThrow(id);
        return toResponse(entity);
    }

    /**
     * Executes the aggregation query configured on a saved widget to feed chart/KPI components.
     */
    @Transactional(readOnly = true)
    public List<MetricResult> getWidgetData(Long id) {
        WidgetConfig widget = findWidgetOrThrow(id);
        if (widget.getDatasetId() == null || widget.getDatasetId().isBlank()) {
            throw new BadRequestException("Widget " + id + " does not have a datasetId configured");
        }
        return executeWidgetQuery(widget);
    }

    /**
     * Batch-loads aggregated query data for every configured widget on a dashboard.
     */
    @Transactional(readOnly = true)
    public Map<Long, List<MetricResult>> getDashboardWidgetsData(Long dashboardId) {
        List<WidgetConfig> widgets = widgetRepository.findByDashboardId(dashboardId);
        Map<Long, List<MetricResult>> resultsByWidgetId = new LinkedHashMap<>();

        for (WidgetConfig widget : widgets) {
            if (widget.getDatasetId() == null || widget.getDatasetId().isBlank()) {
                resultsByWidgetId.put(widget.getId(), Collections.emptyList());
            } else {
                resultsByWidgetId.put(widget.getId(), executeWidgetQuery(widget));
            }
        }
        return resultsByWidgetId;
    }

    @Transactional(readOnly = true)
    public long countWidgetsByDashboard(Long dashboardId) {
        return widgetRepository.countByDashboardId(dashboardId);
    }

    public void deleteWidgetsByDashboard(Long dashboardId) {
        widgetRepository.deleteByDashboardId(dashboardId);
    }

    public WidgetResponse updateWidget(Long id, WidgetRequest request) {
        WidgetConfig entity = findWidgetOrThrow(id);

        entity.setTitle(request.getTitle());
        entity.setWidgetType(request.getWidgetType());
        entity.setDashboardId(request.getDashboardId());
        entity.setDatasetId(request.getDatasetId());
        entity.setGroupByField(request.getGroupByField());
        entity.setMetricField(request.getMetricField());
        entity.setAggregationType(request.getAggregationType());

        WidgetConfig updated = widgetRepository.save(entity);
        return toResponse(updated);
    }

    public void deleteWidget(Long id) {
        if (!widgetRepository.existsById(id)) {
            throw new ResourceNotFoundException("Widget not found with ID: " + id);
        }
        widgetRepository.deleteById(id);
    }

    private List<MetricResult> executeWidgetQuery(WidgetConfig widget) {
        DashboardQueryRequest queryRequest = new DashboardQueryRequest();
        queryRequest.setDatasetId(widget.getDatasetId());
        queryRequest.setGroupByField(widget.getGroupByField());
        queryRequest.setMetricField(
                widget.getMetricField() != null && !widget.getMetricField().isBlank()
                        ? widget.getMetricField()
                        : "metricValue"
        );
        queryRequest.setAggregationType(
                widget.getAggregationType() != null ? widget.getAggregationType() : AggregationType.SUM
        );
        return queryService.executeQuery(queryRequest);
    }

    private WidgetConfig findWidgetOrThrow(Long id) {
        return widgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Widget not found with ID: " + id));
    }

    private WidgetConfig toEntity(WidgetRequest req) {
        WidgetConfig entity = new WidgetConfig();
        entity.setTitle(req.getTitle());
        entity.setWidgetType(req.getWidgetType());
        entity.setDashboardId(req.getDashboardId());
        entity.setDatasetId(req.getDatasetId());
        entity.setGroupByField(req.getGroupByField());
        entity.setMetricField(req.getMetricField());
        entity.setAggregationType(req.getAggregationType());
        return entity;
    }

    private WidgetResponse toResponse(WidgetConfig entity) {
        return new WidgetResponse(
                entity.getId(),
                entity.getTitle(),
                entity.getWidgetType(),
                entity.getDashboardId(),
                entity.getDatasetId(),
                entity.getGroupByField(),
                entity.getMetricField(),
                entity.getAggregationType(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
