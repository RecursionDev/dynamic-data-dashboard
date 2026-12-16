package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.WidgetRequest;
import com.recursiondev.dashboard.dto.response.WidgetResponse;
import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.entity.WidgetConfig;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.DashboardRepository;
import com.recursiondev.dashboard.repository.WidgetConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class WidgetConfigService {

    private final WidgetConfigRepository widgetRepository;
    private final DashboardRepository dashboardRepository;
    private final DatasetService datasetService;

    public WidgetConfigService(
            WidgetConfigRepository widgetRepository,
            DashboardRepository dashboardRepository,
            DatasetService datasetService) {
        this.widgetRepository = widgetRepository;
        this.dashboardRepository = dashboardRepository;
        this.datasetService = datasetService;
    }

    public WidgetResponse createWidget(WidgetRequest request, String email) {
        verifyDashboardAccess(request.getDashboardId(), email);
        verifyDatasetAccess(request.getDatasetId(), email);

        WidgetConfig entity = toEntity(request);
        WidgetConfig saved = widgetRepository.save(entity);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WidgetResponse> getWidgetsByDashboardId(
            Long dashboardId, String email) {

        verifyDashboardAccess(dashboardId, email);

        return widgetRepository.findByDashboardId(dashboardId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WidgetResponse getWidgetById(Long id, String email) {
        WidgetConfig entity = findWidget(id);
        verifyDashboardAccess(entity.getDashboardId(), email);
        return toResponse(entity);
    }

    public WidgetResponse updateWidget(
            Long id, WidgetRequest request, String email) {

        WidgetConfig entity = findWidget(id);

        // Verify ownership of the existing widget's dashboard.
        verifyDashboardAccess(entity.getDashboardId(), email);

        // Also verify ownership of the destination dashboard and dataset.
        verifyDashboardAccess(request.getDashboardId(), email);
        verifyDatasetAccess(request.getDatasetId(), email);

        entity.setTitle(request.getTitle());
        entity.setWidgetType(request.getWidgetType());
        entity.setDashboardId(request.getDashboardId());
        entity.setDatasetId(request.getDatasetId());
        entity.setGroupByField(request.getGroupByField());
        entity.setMetricField(request.getMetricField());
        entity.setAggregationType(request.getAggregationType());

        return toResponse(widgetRepository.save(entity));
    }

    public void deleteWidget(Long id, String email) {
        WidgetConfig entity = findWidget(id);
        verifyDashboardAccess(entity.getDashboardId(), email);
        widgetRepository.delete(entity);
    }

    private WidgetConfig findWidget(Long id) {
        return widgetRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Widget not found"));
    }

    private void verifyDatasetAccess(String datasetId, String email) {
        if (datasetId == null || datasetId.isBlank()) {
            return;
        }

        if (!datasetService.ownsDataset(datasetId, email)) {
            throw new ResourceNotFoundException(
                    "Dataset not found or access denied");
        }
    }

    private Dashboard verifyDashboardAccess(Long dashboardId, String email) {
        return dashboardRepository
                .findByIdAndWorkspace_Owner_Email(dashboardId, email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Dashboard not found or access denied"));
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
