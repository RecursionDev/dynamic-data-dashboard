package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExportServiceTest {

    @Mock
    private DatasetRecordRepository recordRepository;

    @Mock
    private DashboardQueryService queryService;

    @Mock
    private AccessService accessService;

    @InjectMocks
    private ExportService exportService;

    private DatasetRecord record;

    private DashboardQueryRequest request;

    @BeforeEach
    void setUp() {

        record = new DatasetRecord(
                "sales2026",
                "North",
                "Revenue",
                50000.0
        );

        record.setId(1L);

        request = new DashboardQueryRequest();

        request.setWorkspaceId(1L);
        request.setDatasetId("sales2026");
        request.setGroupByField("dimension");
        request.setMetricField("metricValue");
        request.setAggregationType(AggregationType.SUM);
    }

    // Test 1: Dataset CSV export

    @Test
    void testExportDatasetCsv() {

        when(recordRepository
                .findByDatasetIdAndWorkspaceId(
                        "sales2026", 1L))
                .thenReturn(List.of(record));

        byte[] data = exportService.exportDatasetCsv(
                1L, "sales2026");

        String csv = new String(
                data,
                StandardCharsets.UTF_8
        );

        assertTrue(csv.contains("Dataset ID"));
        assertTrue(csv.contains("North"));
        assertTrue(csv.contains("50000.0"));

        verify(accessService)
                .verifyWorkspaceAccess(1L);
    }

    // Test 2: Dataset Excel export

    @Test
    void testExportDatasetExcel() throws IOException {

        when(recordRepository
                .findByDatasetIdAndWorkspaceId(
                        "sales2026", 1L))
                .thenReturn(List.of(record));

        byte[] data = exportService.exportDatasetExcel(
                1L, "sales2026");

        try (Workbook workbook = new XSSFWorkbook(
                new ByteArrayInputStream(data))) {

            Sheet sheet = workbook.getSheet("Dataset");

            assertNotNull(sheet);

            assertEquals(
                    "North",
                    sheet.getRow(1)
                            .getCell(2)
                            .getStringCellValue()
            );

            assertEquals(
                    50000.0,
                    sheet.getRow(1)
                            .getCell(4)
                            .getNumericCellValue()
            );
        }
    }

    // Test 3: Dashboard CSV export

    @Test
    void testExportDashboardCsv() {

        when(queryService.executeQuery(request))
                .thenReturn(List.of(
                        new MetricResult(
                                "North", 50000.0, 2L)
                ));

        byte[] data =
                exportService.exportDashboardCsv(request);

        String csv = new String(
                data,
                StandardCharsets.UTF_8
        );

        assertTrue(csv.contains("Aggregated Value"));
        assertTrue(csv.contains("North"));
        assertTrue(csv.contains("50000.0"));

        verify(queryService).executeQuery(request);
    }

    // Test 4: Dashboard Excel export

    @Test
    void testExportDashboardExcel() throws IOException {

        when(queryService.executeQuery(request))
                .thenReturn(List.of(
                        new MetricResult(
                                "North", 50000.0, 2L)
                ));

        byte[] data =
                exportService.exportDashboardExcel(request);

        try (Workbook workbook = new XSSFWorkbook(
                new ByteArrayInputStream(data))) {

            Sheet sheet =
                    workbook.getSheet("Dashboard Metrics");

            assertNotNull(sheet);

            assertEquals(
                    "North",
                    sheet.getRow(1)
                            .getCell(0)
                            .getStringCellValue()
            );

            assertEquals(
                    50000.0,
                    sheet.getRow(1)
                            .getCell(1)
                            .getNumericCellValue()
            );
        }
    }

    // Test 5: Unauthorized dataset export

    @Test
    void testUnauthorizedDatasetExport() {

        doThrow(new AccessDeniedException(
                "Access denied"))
                .when(accessService)
                .verifyWorkspaceAccess(2L);

        assertThrows(
                AccessDeniedException.class,
                () -> exportService.exportDatasetCsv(
                        2L, "sales2026")
        );

        verifyNoInteractions(recordRepository);
    }

    // Test 6: Unauthorized dashboard export

    @Test
    void testUnauthorizedDashboardExport() {

        when(queryService.executeQuery(request))
                .thenThrow(new AccessDeniedException(
                        "Access denied"));

        assertThrows(
                AccessDeniedException.class,
                () -> exportService
                        .exportDashboardExcel(request)
        );
    }

    // Test 7: CSV formula injection protection

    @Test
    void testCsvFormulaProtection() {

        record.setDimension("=1+1");

        when(recordRepository
                .findByDatasetIdAndWorkspaceId(
                        "sales2026", 1L))
                .thenReturn(List.of(record));

        byte[] data = exportService.exportDatasetCsv(
                1L, "sales2026");

        String csv = new String(
                data,
                StandardCharsets.UTF_8
        );

        assertTrue(csv.contains("'=1+1"));
    }

    // Test 8: Empty dataset export

    @Test
    void testEmptyDatasetExport() {

        when(recordRepository
                .findByDatasetIdAndWorkspaceId(
                        "sales2026", 1L))
                .thenReturn(List.of());

        byte[] data = exportService.exportDatasetCsv(
                1L, "sales2026");

        String csv = new String(
                data,
                StandardCharsets.UTF_8
        );

        assertTrue(csv.contains("Dataset ID"));

        assertEquals(1, csv.lines().count());
    }
}