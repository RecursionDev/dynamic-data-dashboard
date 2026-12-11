package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.dto.response.DatasetSchemaResponse;
import com.recursiondev.dashboard.dto.response.DatasetSummaryResponse;
import com.recursiondev.dashboard.dto.response.PagedResponse;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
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

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatasetServiceTest {

    @Mock
    private DatasetRecordRepository recordRepository;

    @InjectMocks
    private DatasetService datasetService;

    @Test
    @DisplayName("createRecord persists and maps entity to response")
    void testCreateRecord() {
        DatasetRecordRequest request = new DatasetRecordRequest("ds-1", "Books", "revenue", 50.0);
        DatasetRecord savedEntity = new DatasetRecord(1L, "ds-1", "Books", "revenue", 50.0, null, null);

        when(recordRepository.save(any(DatasetRecord.class))).thenReturn(savedEntity);

        DatasetRecordResponse response = datasetService.createRecord(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("ds-1", response.getDatasetId());
        assertEquals("Books", response.getDimension());
        assertEquals(50.0, response.getMetricValue());
    }

    @Test
    @DisplayName("createRecordsBulk saves all items")
    void testCreateRecordsBulk() {
        List<DatasetRecordRequest> requests = List.of(
                new DatasetRecordRequest("ds-1", "A", "val", 10.0),
                new DatasetRecordRequest("ds-1", "B", "val", 20.0)
        );
        List<DatasetRecord> saved = List.of(
                new DatasetRecord(1L, "ds-1", "A", "val", 10.0, null, null),
                new DatasetRecord(2L, "ds-1", "B", "val", 20.0, null, null)
        );

        when(recordRepository.saveAll(anyList())).thenReturn(saved);

        List<DatasetRecordResponse> responses = datasetService.createRecordsBulk(requests);

        assertEquals(2, responses.size());
        verify(recordRepository, times(1)).saveAll(anyList());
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

        List<DatasetRecordResponse> result = datasetService.importCsv("sales-2026", file);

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

        List<DatasetRecordResponse> result = datasetService.importCsv("inv-1", file);

        assertEquals(2, result.size());
        assertEquals("Electronics", result.get(0).getDimension());
        assertEquals(420.0, result.get(0).getMetricValue());
        assertEquals("units", result.get(0).getMetricName());
    }

    @Test
    @DisplayName("importCsv throws BadRequestException for empty file or invalid number")
    void testImportCsvValidationErrors() {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.csv", "text/csv", new byte[0]);
        assertThrows(BadRequestException.class, () -> datasetService.importCsv("ds-1", emptyFile));

        MockMultipartFile badNumberFile = new MockMultipartFile(
                "file", "bad.csv", "text/csv", "dimension,metricValue\nNorth,notANumber\n".getBytes(StandardCharsets.UTF_8)
        );
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> datasetService.importCsv("ds-1", badNumberFile));
        assertTrue(ex.getMessage().contains("line 2"));
    }

    @Test
    @DisplayName("getDatasetSummaries returns summary list from repository")
    void testGetDatasetSummaries() {
        when(recordRepository.findDatasetSummaries()).thenReturn(List.of(
                new DatasetSummaryResponse("ds-1", 12L, 3400.0)
        ));

        List<DatasetSummaryResponse> summaries = datasetService.getDatasetSummaries();

        assertEquals(1, summaries.size());
        assertEquals("ds-1", summaries.get(0).datasetId());
        assertEquals(12L, summaries.get(0).recordCount());
        assertEquals(3400.0, summaries.get(0).totalValue());
    }

    @Test
    @DisplayName("getAllDatasetIds returns distinct IDs from repository")
    void testGetAllDatasetIds() {
        when(recordRepository.findDistinctDatasetIds()).thenReturn(List.of("ds-1", "ds-2"));

        List<String> ids = datasetService.getAllDatasetIds();

        assertEquals(List.of("ds-1", "ds-2"), ids);
    }

    @Test
    @DisplayName("getDatasetSchema returns distinct metadata or throws 404 when missing")
    void testGetDatasetSchema() {
        when(recordRepository.countByDatasetId("ds-1")).thenReturn(5L);
        when(recordRepository.findDistinctDimensionsByDatasetId("ds-1")).thenReturn(List.of("North", "South"));
        when(recordRepository.findDistinctMetricNamesByDatasetId("ds-1")).thenReturn(List.of("revenue"));
        when(recordRepository.findDistinctSecondaryDimensionsByDatasetId("ds-1")).thenReturn(List.of("Q4"));

        DatasetSchemaResponse schema = datasetService.getDatasetSchema("ds-1");

        assertEquals("ds-1", schema.datasetId());
        assertEquals(5L, schema.recordCount());
        assertEquals(List.of("North", "South"), schema.dimensions());
        assertEquals(List.of("revenue"), schema.metricNames());
        assertEquals(List.of("Q4"), schema.secondaryDimensions());

        when(recordRepository.countByDatasetId("missing")).thenReturn(0L);
        assertThrows(ResourceNotFoundException.class, () -> datasetService.getDatasetSchema("missing"));
    }

    @Test
    @DisplayName("getRecordsByDatasetId returns mapped list")
    void testGetRecordsByDatasetId() {
        when(recordRepository.findByDatasetId("ds-1")).thenReturn(List.of(
                new DatasetRecord(1L, "ds-1", "A", "val", 10.0, null, null)
        ));

        List<DatasetRecordResponse> responses = datasetService.getRecordsByDatasetId("ds-1");

        assertEquals(1, responses.size());
        assertEquals("ds-1", responses.get(0).getDatasetId());
    }

    @Test
    @DisplayName("getRecordsByDatasetIdPaged returns paginated records with optional search")
    void testGetRecordsByDatasetIdPaged() {
        Page<DatasetRecord> pageResult = new PageImpl<>(List.of(
                new DatasetRecord(1L, "ds-1", "North", "revenue", 100.0, null, null)
        ));
        when(recordRepository.findByDatasetId(eq("ds-1"), any(Pageable.class))).thenReturn(pageResult);
        when(recordRepository.searchByDatasetId(eq("ds-1"), eq("north"), any(Pageable.class))).thenReturn(pageResult);

        PagedResponse<DatasetRecordResponse> plainPage = datasetService.getRecordsByDatasetIdPaged("ds-1", null, 0, 10);
        assertEquals(1, plainPage.totalElements());

        PagedResponse<DatasetRecordResponse> filteredPage = datasetService.getRecordsByDatasetIdPaged("ds-1", "north", 0, 10);
        assertEquals(1, filteredPage.totalElements());
        assertEquals("North", filteredPage.content().get(0).getDimension());

        assertThrows(BadRequestException.class,
                () -> datasetService.getRecordsByDatasetIdPaged("ds-1", null, -1, 10));
    }

    @Test
    @DisplayName("countRecords returns count from repository")
    void testCountRecords() {
        when(recordRepository.countByDatasetId("ds-1")).thenReturn(42L);

        long count = datasetService.countRecords("ds-1");

        assertEquals(42L, count);
    }

    @Test
    @DisplayName("deleteDataset triggers deletion")
    void testDeleteDataset() {
        datasetService.deleteDataset("ds-1");
        verify(recordRepository, times(1)).deleteByDatasetId("ds-1");
    }
}
