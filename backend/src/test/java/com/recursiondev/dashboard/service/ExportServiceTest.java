package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExportServiceTest {

    private static final String EMAIL = "export-owner@example.com";


    @Mock
    private DatasetService datasetService;

    @Mock
    private DashboardQueryService dashboardQueryService;

    @InjectMocks
    private ExportService exportService;


    private List<DatasetRecordResponse> sampleRecords;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 20, 10, 30, 0);
        sampleRecords = List.of(
                new DatasetRecordResponse(1L, "sales-q4", "North, Region", "revenue", 1500.5, "Q4", now, now),
                new DatasetRecordResponse(2L, "sales-q4", "South \"Main\"", "revenue", 2300.0, "Q4", now, now)
        );
    }

    @Test
    @DisplayName("Should export dataset records to valid UTF-8 CSV with proper quoting")
    void testExportDatasetToCsv_Success() {
        when(datasetService.getRecordsByDatasetId("sales-q4", EMAIL)).thenReturn(sampleRecords);

        byte[] bytes = exportService.exportDatasetToCsv("sales-q4", EMAIL);
        String csv = new String(bytes, StandardCharsets.UTF_8);

        assertTrue(csv.startsWith("ID,Dataset ID,Dimension,Secondary Dimension,Metric Name,Metric Value,Record Date,Created At\n"));
        assertTrue(csv.contains("1,sales-q4,\"North, Region\",Q4,revenue,1500.5,"));
        assertTrue(csv.contains("2,sales-q4,\"South \"\"Main\"\"\",Q4,revenue,2300.0,"));
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when dataset has no records for CSV export")
    void testExportDatasetToCsv_EmptyDataset() {
        when(datasetService.getRecordsByDatasetId("missing-ds", EMAIL)).thenReturn(Collections.emptyList());

        assertThrows(ResourceNotFoundException.class, () -> exportService.exportDatasetToCsv("missing-ds", EMAIL));
    }

    @Test
    @DisplayName("Should throw BadRequestException when datasetId is blank")
    void testExportDatasetToCsv_BlankDatasetId() {
        assertThrows(BadRequestException.class, () -> exportService.exportDatasetToCsv("   ", EMAIL));
    }

    @Test
    @DisplayName("Should export dataset records to valid Excel (.xlsx) workbook")
    void testExportDatasetToExcel_Success() throws Exception {
        when(datasetService.getRecordsByDatasetId("sales-q4", EMAIL)).thenReturn(sampleRecords);

        byte[] bytes = exportService.exportDatasetToExcel("sales-q4", EMAIL);
        assertNotNull(bytes);
        assertTrue(bytes.length > 0);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheet("Dataset Records");
            assertNotNull(sheet);
            assertEquals(3, sheet.getPhysicalNumberOfRows());

            Row header = sheet.getRow(0);
            assertEquals("ID", header.getCell(0).getStringCellValue());
            assertEquals("Metric Value", header.getCell(5).getStringCellValue());

            Row row1 = sheet.getRow(1);
            assertEquals(1.0, row1.getCell(0).getNumericCellValue());
            assertEquals("North, Region", row1.getCell(2).getStringCellValue());
            assertEquals(1500.5, row1.getCell(5).getNumericCellValue());
        }
    }

    @Test
    @DisplayName("Should export dynamic query aggregation results to CSV")
    void testExportQueryResultsToCsv_Success() {
        DashboardQueryRequest request = new DashboardQueryRequest("sales-q4", "dimension", "metricValue", AggregationType.SUM);
        when(dashboardQueryService.executeQuery(any(DashboardQueryRequest.class), eq(EMAIL)))
                .thenReturn(List.of(
                        new MetricResult("North", 4500.0, 3L),
                        new MetricResult("South", 2300.0, 1L)
                ));

        byte[] bytes = exportService.exportQueryResultsToCsv(request, EMAIL);
        String csv = new String(bytes, StandardCharsets.UTF_8);

        assertEquals("Group Key,Value,Count\nNorth,4500.0,3\nSouth,2300.0,1\n", csv);
    }

    @Test
    @DisplayName("Should export dynamic query aggregation results to Excel (.xlsx)")
    void testExportQueryResultsToExcel_Success() throws Exception {
        DashboardQueryRequest request = new DashboardQueryRequest("sales-q4", "dimension", "metricValue", AggregationType.AVG);
        when(dashboardQueryService.executeQuery(any(DashboardQueryRequest.class), eq(EMAIL)))
                .thenReturn(List.of(new MetricResult("North", 1500.0, 3L)));

        byte[] bytes = exportService.exportQueryResultsToExcel(request, EMAIL);
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheet("Query Results");
            assertNotNull(sheet);
            assertEquals(2, sheet.getPhysicalNumberOfRows());

            Row row1 = sheet.getRow(1);
            assertEquals("North", row1.getCell(0).getStringCellValue());
            assertEquals(1500.0, row1.getCell(1).getNumericCellValue());
            assertEquals(3.0, row1.getCell(2).getNumericCellValue());
        }
    }

    @Test
    @DisplayName("Should sanitize unsafe characters in filename parts")
    void testSanitizeFileNamePart() {
        assertEquals("sales_q4-2026", exportService.sanitizeFileNamePart("sales/q4-2026"));
        assertEquals("export", exportService.sanitizeFileNamePart("   "));
    }
}
