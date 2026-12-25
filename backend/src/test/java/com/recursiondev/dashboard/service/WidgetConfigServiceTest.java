package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.request.WidgetRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.dto.response.WidgetResponse;
import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.entity.WidgetConfig;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.enums.WidgetType;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.WidgetConfigRepository;
import com.recursiondev.dashboard.repository.DashboardRepository;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import com.recursiondev.dashboard.repository.UploadedDatasetRepository;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WidgetConfigServiceTest {

    @Mock
    private WidgetConfigRepository widgetRepository;

    @Mock
    private DashboardRepository dashboardRepository;

    @Mock
    private DatasetRecordRepository datasetRepository;

    @Mock
    private UploadedDatasetRepository uploadedDatasetRepository;

    @Mock
    private DashboardQueryService queryService;

    @InjectMocks
    private WidgetConfigService widgetService;

    private WidgetConfig sampleWidget;
    private WidgetRequest sampleRequest;
    private Dashboard dashboard;

    private final String email = "user@example.com";

    @BeforeEach
    void setUp() {

        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                email,
                                null,
                                List.of(
                                        new SimpleGrantedAuthority("ROLE_USER")
                                )
                        ));

        Workspace workspace = new Workspace();

        // Set workspace ID without using setId()
        ReflectionTestUtils.setField(workspace, "id", 1L);

        dashboard = new Dashboard();
        dashboard.setId(10L);
        dashboard.setWorkspace(workspace);

        sampleWidget = new WidgetConfig(
                1L,
                "Revenue by Region",
                WidgetType.BAR_CHART,
                10L,
                "sales-data",
                "dimension",
                "metricValue",
                AggregationType.SUM
        );

        sampleRequest = new WidgetRequest(
                "Revenue by Region",
                WidgetType.BAR_CHART,
                10L,
                "sales-data",
                "dimension",
                "metricValue",
                AggregationType.SUM
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void allowDashboardAccess() {

        when(dashboardRepository
                .findByIdAndWorkspace_Owner_Email(
                        10L, email))
                .thenReturn(Optional.of(dashboard));
    }

    private void allowDatasetAccess() {

        when(datasetRepository
                .existsByDatasetIdAndWorkspaceId(
                        "sales-data", 1L))
                .thenReturn(true);
    }

    // Test 1: Create widget

    @Test
    void testCreateWidget() {

        allowDashboardAccess();
        allowDatasetAccess();

        when(widgetRepository.save(
                any(WidgetConfig.class)))
                .thenReturn(sampleWidget);

        WidgetResponse response =
                widgetService.createWidget(sampleRequest);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Revenue by Region",
                response.getTitle());
    }

    // Test 2: Get widgets by dashboard ID

    @Test
    void testGetWidgetsByDashboardId() {

        allowDashboardAccess();

        when(widgetRepository.findByDashboardId(10L))
                .thenReturn(List.of(sampleWidget));

        List<WidgetResponse> responses =
                widgetService.getWidgetsByDashboardId(10L);

        assertEquals(1, responses.size());
    }

    // Test 3: Get widget by ID

    @Test
    void testGetWidgetById() {

        allowDashboardAccess();

        when(widgetRepository.findById(1L))
                .thenReturn(Optional.of(sampleWidget));

        WidgetResponse response =
                widgetService.getWidgetById(1L);

        assertEquals(1L, response.getId());
    }

    // Test 4: Update widget

    @Test
    void testUpdateWidget() {

        allowDashboardAccess();
        allowDatasetAccess();

        when(widgetRepository.findById(1L))
                .thenReturn(Optional.of(sampleWidget));

        when(widgetRepository.save(
                any(WidgetConfig.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        sampleRequest.setTitle("Updated Revenue");

        WidgetResponse response =
                widgetService.updateWidget(
                        1L, sampleRequest);

        assertEquals(
                "Updated Revenue",
                response.getTitle());
    }

    // Test 5: Delete widget

    @Test
    void testDeleteWidget() {

        allowDashboardAccess();

        when(widgetRepository.findById(1L))
                .thenReturn(Optional.of(sampleWidget));

        widgetService.deleteWidget(1L);

        verify(widgetRepository).delete(sampleWidget);
    }

    // Test 6: Widget not found

    @Test
    void testWidgetNotFound() {

        when(widgetRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.getWidgetById(99L));
    }

    // Test 7: Unauthorized dashboard access

    @Test
    void testUnauthorizedDashboardAccess() {

        when(dashboardRepository
                .findByIdAndWorkspace_Owner_Email(
                        10L, email))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.createWidget(
                        sampleRequest));

        verify(widgetRepository, never())
                .save(any(WidgetConfig.class));
    }

    // Test 8: Unauthorized dataset access

    @Test
    void testUnauthorizedDatasetAccess() {

        allowDashboardAccess();

        when(datasetRepository
                .existsByDatasetIdAndWorkspaceId(
                        "sales-data", 1L))
                .thenReturn(false);

        when(uploadedDatasetRepository
                .findByIdAndWorkspace_Id("sales-data", 1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.createWidget(
                        sampleRequest));

        verify(widgetRepository, never())
                .save(any(WidgetConfig.class));
    }

    // Test 9: Unauthorized widget deletion

    @Test
    void testUnauthorizedWidgetDeletion() {

        when(widgetRepository.findById(1L))
                .thenReturn(Optional.of(sampleWidget));

        when(dashboardRepository
                .findByIdAndWorkspace_Owner_Email(
                        10L, email))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.deleteWidget(1L));

        verify(widgetRepository, never())
                .delete(any(WidgetConfig.class));
    }

    // Test 10: Unauthorized widget update

    @Test
    void testUnauthorizedWidgetUpdate() {

        allowDashboardAccess();

        when(widgetRepository.findById(1L))
                .thenReturn(Optional.of(sampleWidget));

        sampleRequest.setDashboardId(20L);

        when(dashboardRepository
                .findByIdAndWorkspace_Owner_Email(
                        20L, email))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> widgetService.updateWidget(
                        1L, sampleRequest));

        verify(widgetRepository, never())
                .save(any(WidgetConfig.class));
    }

    @Test
    void testGetWidgetDataAndBatchDashboardOperations() {
        allowDashboardAccess();

        WidgetConfig blankWidget = new WidgetConfig(
                2L, "Blank", WidgetType.KPI_CARD, 10L, null, null, "metricValue", AggregationType.COUNT
        );

        when(widgetRepository.findById(1L)).thenReturn(Optional.of(sampleWidget));
        when(widgetRepository.findByDashboardId(10L)).thenReturn(List.of(sampleWidget, blankWidget));
        when(queryService.executeQuery(any(DashboardQueryRequest.class)))
                .thenReturn(List.of(new MetricResult("North", 2400.0, 4L)));

        List<MetricResult> singleData = widgetService.getWidgetData(1L);
        assertEquals(1, singleData.size());
        assertEquals("North", singleData.get(0).getGroupKey());

        Map<Long, List<MetricResult>> batch = widgetService.getDashboardWidgetsData(10L);
        assertEquals(2, batch.size());
        assertEquals(1, batch.get(1L).size());
        assertTrue(batch.get(2L).isEmpty());

        when(widgetRepository.countByDashboardId(10L)).thenReturn(2L);
        assertEquals(2L, widgetService.countWidgetsByDashboard(10L));

        widgetService.deleteWidgetsByDashboard(10L);
        verify(widgetRepository).deleteByDashboardId(10L);
    }
}
