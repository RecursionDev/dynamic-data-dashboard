package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.WidgetRequest;
import com.recursiondev.dashboard.dto.response.WidgetResponse;
import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.entity.WidgetConfig;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.enums.WidgetType;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.DashboardRepository;
import com.recursiondev.dashboard.repository.WidgetConfigRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WidgetConfigServiceTest {

    private static final String OWNER = "owner@example.com";

    @Mock
    private WidgetConfigRepository widgetRepository;

    @Mock
    private DashboardRepository dashboardRepository;

    @Mock
    private DatasetService datasetService;

    @InjectMocks
    private WidgetConfigService widgetService;

    private WidgetConfig sampleWidget;
    private WidgetRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleWidget = new WidgetConfig(
                1L,
                "Revenue by Category",
                WidgetType.BAR_CHART,
                10L,
                "sales-data",
                "dimension",
                "metricValue",
                AggregationType.SUM
        );

        sampleRequest = new WidgetRequest(
                "Revenue by Category",
                WidgetType.BAR_CHART,
                10L,
                "sales-data",
                "dimension",
                "metricValue",
                AggregationType.SUM
        );
    }

    private void allowDashboardAccess(Long dashboardId) {
        when(dashboardRepository.findByIdAndWorkspace_Owner_Email(
                dashboardId, OWNER
        )).thenReturn(Optional.of(mock(Dashboard.class)));
    }

    private void allowDatasetAccess(String datasetId) {
        when(datasetService.ownsDataset(datasetId, OWNER)).thenReturn(true);
    }

    @Test
    void createWidgetPersistsAndMapsResponse() {
        allowDashboardAccess(10L);
        allowDatasetAccess("sales-data");
        when(widgetRepository.save(any(WidgetConfig.class))).thenReturn(sampleWidget);

        WidgetResponse response = widgetService.createWidget(sampleRequest, OWNER);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Revenue by Category", response.getTitle());
        assertEquals(WidgetType.BAR_CHART, response.getWidgetType());
        assertEquals(10L, response.getDashboardId());
    }

    @Test
    void createWidgetRejectsDashboardOwnedByAnotherUser() {
        when(dashboardRepository.findByIdAndWorkspace_Owner_Email(
                10L, OWNER
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.createWidget(sampleRequest, OWNER)
        );

        verify(widgetRepository, never()).save(any());
    }


    @Test
    void createWidgetRejectsDatasetOwnedByAnotherUser() {
        allowDashboardAccess(10L);
        when(datasetService.ownsDataset("sales-data", OWNER)).thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.createWidget(sampleRequest, OWNER)
        );

        verify(widgetRepository, never()).save(any());
    }

    @Test
    void updateWidgetRejectsDatasetOwnedByAnotherUser() {
        when(widgetRepository.findById(1L)).thenReturn(Optional.of(sampleWidget));
        allowDashboardAccess(10L);
        when(datasetService.ownsDataset("sales-data", OWNER)).thenReturn(false);

        WidgetRequest updateRequest = new WidgetRequest(
                "Updated Title",
                WidgetType.PIE_CHART,
                10L,
                "sales-data",
                "dimension",
                "metricValue",
                AggregationType.AVG
        );

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.updateWidget(1L, updateRequest, OWNER)
        );

        verify(widgetRepository, never()).save(any());
    }

    @Test
    void getWidgetsByDashboardIdReturnsWidgetsList() {
        allowDashboardAccess(10L);
        when(widgetRepository.findByDashboardId(10L))
                .thenReturn(List.of(sampleWidget));

        List<WidgetResponse> responses =
                widgetService.getWidgetsByDashboardId(10L, OWNER);

        assertEquals(1, responses.size());
        assertEquals("Revenue by Category", responses.get(0).getTitle());
    }

    @Test
    void getWidgetsByDashboardIdRejectsUnauthorizedUser() {
        when(dashboardRepository.findByIdAndWorkspace_Owner_Email(
                10L, OWNER
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.getWidgetsByDashboardId(10L, OWNER)
        );

        verify(widgetRepository, never()).findByDashboardId(any());
    }

    @Test
    void getWidgetByIdReturnsWidgetWhenFound() {
        when(widgetRepository.findById(1L)).thenReturn(Optional.of(sampleWidget));
        allowDashboardAccess(10L);

        WidgetResponse response = widgetService.getWidgetById(1L, OWNER);

        assertNotNull(response);
        assertEquals(1L, response.getId());
    }

    @Test
    void getWidgetByIdRejectsUnauthorizedUser() {
        when(widgetRepository.findById(1L)).thenReturn(Optional.of(sampleWidget));
        when(dashboardRepository.findByIdAndWorkspace_Owner_Email(
                10L, OWNER
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.getWidgetById(1L, OWNER)
        );
    }

    @Test
    void getWidgetByIdThrowsWhenWidgetDoesNotExist() {
        when(widgetRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.getWidgetById(99L, OWNER)
        );
    }

    @Test
    void updateWidgetUpdatesAndReturnsSavedWidget() {
        allowDashboardAccess(10L);
        allowDatasetAccess("sales-data");
        when(widgetRepository.findById(1L)).thenReturn(Optional.of(sampleWidget));
        when(widgetRepository.save(any(WidgetConfig.class))).thenReturn(sampleWidget);

        WidgetRequest updateRequest = new WidgetRequest(
                "Updated Title",
                WidgetType.PIE_CHART,
                10L,
                "sales-data",
                "dimension",
                "metricValue",
                AggregationType.AVG
        );

        WidgetResponse response =
                widgetService.updateWidget(1L, updateRequest, OWNER);

        assertNotNull(response);
        verify(widgetRepository).save(sampleWidget);
        verify(dashboardRepository, times(2))
                .findByIdAndWorkspace_Owner_Email(10L, OWNER);
    }

    @Test
    void updateWidgetRejectsUnauthorizedDestinationDashboard() {
        when(widgetRepository.findById(1L)).thenReturn(Optional.of(sampleWidget));
        allowDashboardAccess(10L);

        WidgetRequest updateRequest = new WidgetRequest(
                "Moved Widget",
                WidgetType.PIE_CHART,
                20L,
                "sales-data",
                "dimension",
                "metricValue",
                AggregationType.AVG
        );

        when(dashboardRepository.findByIdAndWorkspace_Owner_Email(
                20L, OWNER
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.updateWidget(1L, updateRequest, OWNER)
        );

        verify(widgetRepository, never()).save(any());
    }

    @Test
    void deleteWidgetDeletesExistingAuthorizedWidget() {
        when(widgetRepository.findById(1L)).thenReturn(Optional.of(sampleWidget));
        allowDashboardAccess(10L);

        widgetService.deleteWidget(1L, OWNER);

        verify(widgetRepository).delete(sampleWidget);
    }

    @Test
    void deleteWidgetRejectsUnauthorizedUser() {
        when(widgetRepository.findById(1L)).thenReturn(Optional.of(sampleWidget));
        when(dashboardRepository.findByIdAndWorkspace_Owner_Email(
                10L, OWNER
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.deleteWidget(1L, OWNER)
        );

        verify(widgetRepository, never()).delete(any(WidgetConfig.class));
    }

    @Test
    void deleteWidgetThrowsWhenWidgetDoesNotExist() {
        when(widgetRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.deleteWidget(99L, OWNER)
        );
    }
}
