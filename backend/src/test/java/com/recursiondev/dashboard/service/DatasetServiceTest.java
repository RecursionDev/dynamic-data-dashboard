package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.dto.response.DatasetSchemaResponse;
import com.recursiondev.dashboard.dto.response.DatasetSummaryResponse;
import com.recursiondev.dashboard.dto.response.PagedResponse;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatasetServiceTest {

    @Mock
    private DatasetRecordRepository recordRepository;

    @Mock
    private AccessService accessService;

    @InjectMocks
    private DatasetService datasetService;

    private Workspace workspace;
    private DatasetRecord record;
    private final String email = "owner@example.com";

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        email, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))
                )
        );
        workspace = new Workspace();
        ReflectionTestUtils.setField(workspace, "id", 1L);
        lenient().when(accessService.verifyWorkspaceAccess(1L, email)).thenReturn(workspace);

        record = new DatasetRecord();
        record.setId(1L);
        record.setDatasetId("sales2026");
        record.setDimension("North");
        record.setMetricName("Revenue");
        record.setMetricValue(50000.0);
    }

    @Test
    @DisplayName("createRecord persists and maps entity to response")
    void testCreateRecord() {
        DatasetRecordRequest request = new DatasetRecordRequest("ds-1", "Books", "revenue", 50.0);
        request.setWorkspaceId(1L);
        DatasetRecord savedEntity = new DatasetRecord(1L, "ds-1", "Books", "revenue", 50.0, null, null);
        when(recordRepository.save(any(DatasetRecord.class))).thenReturn(savedEntity);

        DatasetRecordResponse response = datasetService.createRecord(request);

        assertNotNull(response);
        assertEquals("Books", response.getDimension());
        verify(recordRepository).save(any(DatasetRecord.class));
    }

    @Test
    void testGetDatasetRecords() {
        when(recordRepository.findByDatasetIdAndWorkspaceId("sales2026", 1L))
                .thenReturn(List.of(record));

        var results = datasetService.getRecordsByDatasetId("sales2026", 1L);

        assertEquals(1, results.size());
        verify(accessService).verifyWorkspaceAccess(1L, email);
    }

    @Test
    @DisplayName("createRecordsBulk saves all workspace-verified items")
    void testCreateRecordsBulk() {
        DatasetRecordRequest req1 = new DatasetRecordRequest("ds-1", "A", "val", 10.0);
        req1.setWorkspaceId(1L);
        DatasetRecordRequest req2 = new DatasetRecordRequest("ds-1", "B", "val", 20.0);
        req2.setWorkspaceId(1L);

        List<DatasetRecord> saved = List.of(
                new DatasetRecord(1L, "ds-1", "A", "val", 10.0, null, null),
                new DatasetRecord(2L, "ds-1", "B", "val", 20.0, null, null)
        );
        when(recordRepository.saveAll(anyList())).thenReturn(saved);

        List<DatasetRecordResponse> responses = datasetService.createRecordsBulk(List.of(req1, req2));

        assertEquals(2, responses.size());
        verify(recordRepository, times(1)).saveAll(anyList());
    }

    // Test 2: Empty dataset

    @Test
    void testEmptyDataset() {
        when(recordRepository.findByDatasetIdAndWorkspaceId("sales2026", 1L))
                .thenReturn(List.of());

        var results = datasetService.getRecordsByDatasetId("sales2026", 1L);

        assertTrue(results.isEmpty());
    }

    @Test
    @DisplayName("importCsv parses header-mapped CSV with quoted fields and saves records")
    void testImportCsvWithHeaders() {
        String csvContent = """
                dimension,metricName,metricValue,secondaryDimension
                "North, Region",revenue,1250.5,Q4
                South,revenue,800,Q4
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file", "sales.csv", "text/csv", csvContent.getBytes(StandardCharsets.UTF_8)
        );

        when(recordRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        List<DatasetRecordResponse> result = datasetService.importCsv("sales-2026", 1L, file);

        assertEquals(2, result.size());
        assertEquals("North, Region", result.get(0).getDimension());
        assertEquals("revenue", result.get(0).getMetricName());
        assertEquals(1250.5, result.get(0).getMetricValue());
        assertEquals("Q4", result.get(0).getSecondaryDimension());
    }

    @Test
    @DisplayName("importCsv supports positional CSV rows without header")
    void testImportCsvPositional() {
        String csvContent = "Electronics,420.0,units\nFurniture,180.0,units\n";
        MockMultipartFile file = new MockMultipartFile(
                "file", "pos.csv", "text/csv", csvContent.getBytes(StandardCharsets.UTF_8)
        );

        when(recordRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        List<DatasetRecordResponse> result = datasetService.importCsv("inv-1", 1L, file);

        assertEquals(2, result.size());
        assertEquals("Electronics", result.get(0).getDimension());
        assertEquals(420.0, result.get(0).getMetricValue());
        assertEquals("units", result.get(0).getMetricName());
    }

    @Test
    @DisplayName("importCsv throws BadRequestException for empty file or invalid number")
    void testImportCsvValidationErrors() {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.csv", "text/csv", new byte[0]);
        assertThrows(BadRequestException.class, () -> datasetService.importCsv("ds-1", 1L, emptyFile));

        MockMultipartFile badNumberFile = new MockMultipartFile(
                "file", "bad.csv", "text/csv", "dimension,metricValue\nNorth,notANumber\n".getBytes(StandardCharsets.UTF_8)
        );
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> datasetService.importCsv("ds-1", 1L, badNumberFile));
        assertTrue(ex.getMessage().contains("line 2"));
    }

    @Test
    @DisplayName("getDatasetSummaries returns summary list from workspace repository")
    void testGetDatasetSummaries() {
        when(recordRepository.findDatasetSummariesByWorkspaceId(1L)).thenReturn(List.of(
                new DatasetSummaryResponse("ds-1", 12L, 3400.0)
        ));

        List<DatasetSummaryResponse> summaries = datasetService.getDatasetSummaries(1L);

        assertEquals(1, summaries.size());
        assertEquals("ds-1", summaries.get(0).datasetId());
        assertEquals(12L, summaries.get(0).recordCount());
        assertEquals(3400.0, summaries.get(0).totalValue());
    }

    @Test
    @DisplayName("getAllDatasetIds returns distinct IDs from workspace repository")
    void testGetAllDatasetIds() {
        when(recordRepository.findDistinctDatasetIdsByWorkspaceId(1L)).thenReturn(List.of("ds-1", "ds-2"));

        List<String> ids = datasetService.getAllDatasetIds(1L);

        assertEquals(List.of("ds-1", "ds-2"), ids);
    }

    @Test
    @DisplayName("getDatasetSchema returns distinct metadata or throws 404 when missing")
    void testGetDatasetSchema() {
        when(recordRepository.countByDatasetIdAndWorkspaceId("ds-1", 1L)).thenReturn(5L);
        when(recordRepository.findDistinctDimensionsByDatasetIdAndWorkspaceId("ds-1", 1L)).thenReturn(List.of("North", "South"));
        when(recordRepository.findDistinctMetricNamesByDatasetIdAndWorkspaceId("ds-1", 1L)).thenReturn(List.of("revenue"));
        when(recordRepository.findDistinctSecondaryDimensionsByDatasetIdAndWorkspaceId("ds-1", 1L)).thenReturn(List.of("Q4"));

        DatasetSchemaResponse schema = datasetService.getDatasetSchema("ds-1", 1L);

        assertEquals("ds-1", schema.datasetId());
        assertEquals(5L, schema.recordCount());
        assertEquals(List.of("North", "South"), schema.dimensions());
        assertEquals(List.of("revenue"), schema.metricNames());
        assertEquals(List.of("Q4"), schema.secondaryDimensions());

        when(recordRepository.countByDatasetIdAndWorkspaceId("missing", 1L)).thenReturn(0L);
        assertThrows(ResourceNotFoundException.class, () -> datasetService.getDatasetSchema("missing", 1L));
    }

    @Test
    @DisplayName("getRecordsByDatasetId returns mapped list")
    void testGetRecordsByDatasetId() {
        when(recordRepository.findByDatasetIdAndWorkspaceId("ds-1", 1L)).thenReturn(List.of(
                new DatasetRecord(1L, "ds-1", "A", "val", 10.0, null, null)
        ));

        List<DatasetRecordResponse> responses = datasetService.getRecordsByDatasetId("ds-1", 1L);
        assertEquals(1, responses.size());
    }

    // Test 3: Count records

    @Test
    @DisplayName("getRecordsByDatasetIdPaged returns paginated records with optional search")
    void testGetRecordsByDatasetIdPaged() {
        Page<DatasetRecord> pageResult = new PageImpl<>(List.of(
                new DatasetRecord(1L, "ds-1", "North", "revenue", 100.0, null, null)
        ));
        when(recordRepository.findByDatasetIdAndWorkspaceId(eq("ds-1"), eq(1L), any(Pageable.class))).thenReturn(pageResult);
        when(recordRepository.searchByDatasetIdAndWorkspaceId(eq("ds-1"), eq(1L), eq("north"), any(Pageable.class))).thenReturn(pageResult);

        PagedResponse<DatasetRecordResponse> plainPage = datasetService.getRecordsByDatasetIdPaged("ds-1", 1L, null, 0, 10);
        assertEquals(1, plainPage.totalElements());

        PagedResponse<DatasetRecordResponse> filteredPage = datasetService.getRecordsByDatasetIdPaged("ds-1", 1L, "north", 0, 10);
        assertEquals(1, filteredPage.totalElements());
        assertEquals("North", filteredPage.content().get(0).getDimension());

        assertThrows(BadRequestException.class,
                () -> datasetService.getRecordsByDatasetIdPaged("ds-1", 1L, null, -1, 10));
    }

    @Test
    @DisplayName("countRecords returns count from repository")
    void testCountRecords() {
        when(recordRepository.countByDatasetIdAndWorkspaceId("ds-1", 1L)).thenReturn(3L);

        long count = datasetService.countRecords("ds-1", 1L);

        assertEquals(3L, count);
    }

    // Test 4: Dataset exists & delete

    @Test
    @DisplayName("deleteDataset triggers deletion")
    void testDeleteDataset() {
        when(recordRepository.existsByDatasetIdAndWorkspaceId("ds-1", 1L)).thenReturn(true);

        datasetService.deleteDataset("ds-1", 1L);

        verify(recordRepository, times(1)).deleteByDatasetIdAndWorkspaceId("ds-1", 1L);
    }

    @Test
    void testDatasetExists() {
        when(recordRepository.existsByDatasetIdAndWorkspaceId("sales2026", 1L)).thenReturn(true);

        assertTrue(datasetService.datasetExists("sales2026", 1L));
    }

    // Test 5: Dataset does not exist

    @Test
    void testDatasetDoesNotExist() {
        when(recordRepository.existsByDatasetIdAndWorkspaceId("unknown", 1L)).thenReturn(false);

        assertFalse(datasetService.datasetExists("unknown", 1L));
    }

    // Test 6: Unauthorized dataset access

    @Test
    void testUnauthorizedDatasetAccess() {
        doThrow(new AccessDeniedException("Access denied"))
                .when(accessService)
                .verifyWorkspaceAccess(2L, email);

        assertThrows(
                AccessDeniedException.class,
                () -> datasetService.getRecordsByDatasetId("sales2026", 2L)
        );

        verifyNoInteractions(recordRepository);
    }

    // Test 7: Unauthorized dataset deletion

    @Test
    void testUnauthorizedDatasetDeletion() {
        doThrow(new AccessDeniedException("Access denied"))
                .when(accessService)
                .verifyWorkspaceAccess(2L, email);

        assertThrows(
                AccessDeniedException.class,
                () -> datasetService.deleteDataset("sales2026", 2L)
        );

        verifyNoInteractions(recordRepository);
    }
}