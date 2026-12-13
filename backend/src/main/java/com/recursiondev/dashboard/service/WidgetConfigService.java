package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.WidgetRequest;
import com.recursiondev.dashboard.dto.response.WidgetResponse;
import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.entity.WidgetConfig;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.WidgetConfigRepository;
import com.recursiondev.dashboard.repository.DashboardRepository;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class WidgetConfigService {

    private final WidgetConfigRepository widgetRepository;
    private final DashboardRepository dashboardRepository;
    private final DatasetRecordRepository datasetRepository;

    public WidgetConfigService(
            WidgetConfigRepository widgetRepository,
            DashboardRepository dashboardRepository,
            DatasetRecordRepository datasetRepository) {

        this.widgetRepository = widgetRepository;
        this.dashboardRepository = dashboardRepository;
        this.datasetRepository = datasetRepository;
    }

    // Get authenticated user's email

    private String getCurrentUserEmail() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(
                authentication.getName())) {

            throw new AccessDeniedException(
                    "Authentication required");
        }

        return authentication.getName();
    }

    // Verify dashboard ownership

    private Dashboard verifyDashboardAccess(Long dashboardId) {

        return dashboardRepository
                .findByIdAndWorkspace_Owner_Email(
                        dashboardId,
                        getCurrentUserEmail())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Dashboard not found or access denied"));
    }

    // Verify that dataset belongs to dashboard workspace

    private void verifyDatasetAccess(
            String datasetId, Long workspaceId) {

        if (datasetId == null || datasetId.isBlank()) {
            throw new IllegalArgumentException(
                    "Dataset ID is required");
        }

        boolean exists = datasetRepository
                .existsByDatasetIdAndWorkspaceId(
                        datasetId, workspaceId);

        if (!exists) {
            throw new ResourceNotFoundException(
                    "Dataset not found in this workspace");
        }
    }

    // Retrieve widget and verify its dashboard ownership

    private WidgetConfig getAuthorizedWidget(Long id) {

        WidgetConfig widget = widgetRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Widget not found"));

        verifyDashboardAccess(widget.getDashboardId());

        return widget;
    }

    // 1. Create widget

    public WidgetResponse createWidget(
            WidgetRequest request) {

        Dashboard dashboard =
                verifyDashboardAccess(
                        request.getDashboardId());

        verifyDatasetAccess(
                request.getDatasetId(),
                dashboard.getWorkspace().getId());

        WidgetConfig entity = toEntity(request);

        WidgetConfig saved =
                widgetRepository.save(entity);

        return toResponse(saved);
    }

    // 2. Get all widgets belonging to a dashboard

    @Transactional(readOnly = true)
    public List<WidgetResponse> getWidgetsByDashboardId(
            Long dashboardId) {

        verifyDashboardAccess(dashboardId);

        return widgetRepository
                .findByDashboardId(dashboardId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // 3. Get individual widget

    @Transactional(readOnly = true)
    public WidgetResponse getWidgetById(Long id) {

        WidgetConfig entity = getAuthorizedWidget(id);

        return toResponse(entity);
    }

    // 4. Update widget

    public WidgetResponse updateWidget(
            Long id, WidgetRequest request) {

        WidgetConfig entity = getAuthorizedWidget(id);

        // Verify destination dashboard ownership

        Dashboard dashboard =
                verifyDashboardAccess(
                        request.getDashboardId());

        // Verify dataset belongs to destination workspace

        verifyDatasetAccess(
                request.getDatasetId(),
                dashboard.getWorkspace().getId());

        entity.setTitle(request.getTitle());

        entity.setWidgetType(request.getWidgetType());

        entity.setDashboardId(request.getDashboardId());

        entity.setDatasetId(request.getDatasetId());

        entity.setGroupByField(request.getGroupByField());

        entity.setMetricField(request.getMetricField());

        entity.setAggregationType(
                request.getAggregationType());

        WidgetConfig updated =
                widgetRepository.save(entity);

        return toResponse(updated);
    }

    // 5. Delete widget

    public void deleteWidget(Long id) {

        WidgetConfig entity = getAuthorizedWidget(id);

        widgetRepository.delete(entity);
    }

    // Convert request DTO into entity

    private WidgetConfig toEntity(WidgetRequest request) {

        WidgetConfig entity = new WidgetConfig();

        entity.setTitle(request.getTitle());

        entity.setWidgetType(request.getWidgetType());

        entity.setDashboardId(request.getDashboardId());

        entity.setDatasetId(request.getDatasetId());

        entity.setGroupByField(request.getGroupByField());

        entity.setMetricField(request.getMetricField());

        entity.setAggregationType(
                request.getAggregationType());

        return entity;
    }

    // Convert entity into response DTO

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