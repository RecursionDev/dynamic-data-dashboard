package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.request.WidgetRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.dto.response.WidgetResponse;
import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.entity.WidgetConfig;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.DashboardRepository;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import com.recursiondev.dashboard.repository.WidgetConfigRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
    private final DashboardRepository dashboardRepository;
    private final DatasetRecordRepository datasetRepository;
    private final DashboardQueryService queryService;

    public WidgetConfigService(
            WidgetConfigRepository widgetRepository,
            DashboardRepository dashboardRepository,
            DatasetRecordRepository datasetRepository,
            DashboardQueryService queryService
    ) {
        this.widgetRepository = widgetRepository;
        this.dashboardRepository = dashboardRepository;
        this.datasetRepository = datasetRepository;
        this.queryService = queryService;
    }

    private String getCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException("Authentication required");
        }
        return authentication.getName();
    }

    private Dashboard verifyDashboardAccess(Long dashboardId) {
        return dashboardRepository
                .findByIdAndWorkspace_Owner_Email(dashboardId, getCurrentUserEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Dashboard not found or access denied"));
    }

    private void verifyDatasetAccess(String datasetId, Long workspaceId) {
        if (datasetId == null || datasetId.isBlank()) {
            throw new IllegalArgumentException("Dataset ID is required");
        }
        boolean exists = datasetRepository.existsByDatasetIdAndWorkspaceId(datasetId, workspaceId);
        if (!exists) {
            throw new ResourceNotFoundException("Dataset not found in this workspace");
        }
    }

    private WidgetConfig getAuthorizedWidget(Long id) {
        WidgetConfig widget = widgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Widget not found"));
        verifyDashboardAccess(widget.getDashboardId());
        return widget;
    }

    public WidgetResponse createWidget(WidgetRequest request) {
        Dashboard dashboard = verifyDashboardAccess(request.getDashboardId());
        verifyDatasetAccess(request.getDatasetId(), dashboard.getWorkspace().getId());

        WidgetConfig entity = toEntity(request);
        WidgetConfig saved = widgetRepository.save(entity);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WidgetResponse> getWidgetsByDashboardId(Long dashboardId) {
        verifyDashboardAccess(dashboardId);
        return widgetRepository.findByDashboardId(dashboardId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public WidgetResponse getWidgetById(Long id) {
        WidgetConfig entity = getAuthorizedWidget(id);
        return toResponse(entity);
    }

    /**
     * Executes the aggregation query configured on a saved widget within its dashboard's workspace.
     */
    @Transactional(readOnly = true)
    public List<MetricResult> getWidgetData(Long id) {
        WidgetConfig widget = widgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Widget not found"));
        Dashboard dashboard = verifyDashboardAccess(widget.getDashboardId());

        if (widget.getDatasetId() == null || widget.getDatasetId().isBlank()) {
            throw new BadRequestException("Widget " + id + " does not have a datasetId configured");
        }
        return executeWidgetQuery(widget, dashboard.getWorkspace().getId());
    }

    /**
     * Batch-loads aggregated query data for every configured widget on an authorized dashboard.
     */
    @Transactional(readOnly = true)
    public Map<Long, List<MetricResult>> getDashboardWidgetsData(Long dashboardId) {
        Dashboard dashboard = verifyDashboardAccess(dashboardId);
        Long workspaceId = dashboard.getWorkspace().getId();

        List<WidgetConfig> widgets = widgetRepository.findByDashboardId(dashboardId);
        Map<Long, List<MetricResult>> resultsByWidgetId = new LinkedHashMap<>();
        for (WidgetConfig widget : widgets) {
            if (widget.getDatasetId() == null || widget.getDatasetId().isBlank()) {
                resultsByWidgetId.put(widget.getId(), Collections.emptyList());
            } else {
                resultsByWidgetId.put(widget.getId(), executeWidgetQuery(widget, workspaceId));
            }
        }
        return resultsByWidgetId;
    }

    @Transactional(readOnly = true)
    public long countWidgetsByDashboard(Long dashboardId) {
        verifyDashboardAccess(dashboardId);
        return widgetRepository.countByDashboardId(dashboardId);
    }

    public void deleteWidgetsByDashboard(Long dashboardId) {
        verifyDashboardAccess(dashboardId);
        widgetRepository.deleteByDashboardId(dashboardId);
    }

    public WidgetResponse updateWidget(Long id, WidgetRequest request) {
        WidgetConfig entity = getAuthorizedWidget(id);
        Dashboard dashboard = verifyDashboardAccess(request.getDashboardId());
        verifyDatasetAccess(request.getDatasetId(), dashboard.getWorkspace().getId());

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
        WidgetConfig entity = getAuthorizedWidget(id);
        widgetRepository.delete(entity);
    }

    private List<MetricResult> executeWidgetQuery(WidgetConfig widget, Long workspaceId) {
        DashboardQueryRequest queryRequest = new DashboardQueryRequest();
        queryRequest.setWorkspaceId(workspaceId);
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

    private WidgetConfig toEntity(WidgetRequest request) {
        WidgetConfig entity = new WidgetConfig();
        entity.setTitle(request.getTitle());
        entity.setWidgetType(request.getWidgetType());
        entity.setDashboardId(request.getDashboardId());
        entity.setDatasetId(request.getDatasetId());
        entity.setGroupByField(request.getGroupByField());
        entity.setMetricField(request.getMetricField());
        entity.setAggregationType(request.getAggregationType());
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
