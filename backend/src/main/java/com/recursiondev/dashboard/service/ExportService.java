package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Generates downloadable CSV and Excel (.xlsx) reports for datasets and dynamic query results.
 */
@Service
public class ExportService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private static final String[] DATASET_HEADERS = {
            "ID", "Dataset ID", "Dimension", "Secondary Dimension",
            "Metric Name", "Metric Value", "Record Date", "Created At"
    };

    private static final String[] QUERY_HEADERS = {
            "Group Key", "Value", "Count"
    };

    private final DatasetService datasetService;
    private final DashboardQueryService dashboardQueryService;

    public ExportService(DatasetService datasetService, DashboardQueryService dashboardQueryService) {
        this.datasetService = datasetService;
        this.dashboardQueryService = dashboardQueryService;
    }

    /**
     * Exports all records of a dataset as a UTF-8 CSV byte array with formula-injection protection.
     */
    public byte[] exportDatasetToCsv(String datasetId) {
        List<DatasetRecordResponse> records = fetchDatasetRecordsOrThrow(datasetId);
        StringBuilder csv = new StringBuilder();
        appendCsvRow(csv, (Object[]) DATASET_HEADERS);

        for (DatasetRecordResponse record : records) {
            appendCsvRow(
                    csv,
                    record.getId(),
                    protectFormula(record.getDatasetId()),
                    protectFormula(record.getDimension()),
                    protectFormula(record.getSecondaryDimension()),
                    protectFormula(record.getMetricName()),
                    record.getMetricValue(),
                    formatDate(record.getRecordDate()),
                    formatDate(record.getCreatedAt())
            );
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Alias compatible with /api/exports endpoint including UTF-8 BOM for spreadsheet tools.
     */
    public byte[] exportDatasetCsv(String datasetId) {
        byte[] csvBytes = exportDatasetToCsv(datasetId);
        byte[] bom = "\uFEFF".getBytes(StandardCharsets.UTF_8);
        byte[] combined = new byte[bom.length + csvBytes.length];
        System.arraycopy(bom, 0, combined, 0, bom.length);
        System.arraycopy(csvBytes, 0, combined, bom.length, csvBytes.length);
        return combined;
    }

    /**
     * Exports all records of a dataset as an Apache POI Excel (.xlsx) workbook.
     */
    public byte[] exportDatasetToExcel(String datasetId) {
        List<DatasetRecordResponse> records = fetchDatasetRecordsOrThrow(datasetId);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Dataset Records");
            writeHeaderRow(workbook, sheet, DATASET_HEADERS);

            int rowIdx = 1;
            for (DatasetRecordResponse record : records) {
                Row row = sheet.createRow(rowIdx++);
                setNumericOrBlankCell(row, 0, record.getId());
                row.createCell(1).setCellValue(safeString(record.getDatasetId()));
                row.createCell(2).setCellValue(safeString(record.getDimension()));
                row.createCell(3).setCellValue(safeString(record.getSecondaryDimension()));
                row.createCell(4).setCellValue(safeString(record.getMetricName()));
                setNumericOrBlankCell(row, 5, record.getMetricValue());
                row.createCell(6).setCellValue(formatDate(record.getRecordDate()));
                row.createCell(7).setCellValue(formatDate(record.getCreatedAt()));
            }

            autoSizeColumns(sheet, DATASET_HEADERS.length);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate Excel export for dataset: " + datasetId, ex);
        }
    }

    /**
     * Executes a dynamic dashboard query and exports aggregated results as CSV.
     */
    public byte[] exportQueryResultsToCsv(DashboardQueryRequest request) {
        List<MetricResult> results = dashboardQueryService.executeQuery(request);
        StringBuilder csv = new StringBuilder();
        appendCsvRow(csv, (Object[]) QUERY_HEADERS);

        for (MetricResult result : results) {
            appendCsvRow(csv, protectFormula(result.getGroupKey()), result.getValue(), result.getCount());
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Executes a dynamic dashboard query and exports aggregated results as an Excel (.xlsx) workbook.
     */
    public byte[] exportQueryResultsToExcel(DashboardQueryRequest request) {
        List<MetricResult> results = dashboardQueryService.executeQuery(request);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Query Results");
            writeHeaderRow(workbook, sheet, QUERY_HEADERS);

            int rowIdx = 1;
            for (MetricResult result : results) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(safeString(result.getGroupKey()));
                setNumericOrBlankCell(row, 1, result.getValue());
                setNumericOrBlankCell(row, 2, result.getCount());
            }

            autoSizeColumns(sheet, QUERY_HEADERS.length);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate Excel export for dashboard query", ex);
        }
    }

    /**
     * Produces a safe filename component from a user-supplied dataset identifier.
     */
    public String sanitizeFileNamePart(String raw) {
        if (raw == null || raw.isBlank()) {
            return "export";
        }
        return raw.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private List<DatasetRecordResponse> fetchDatasetRecordsOrThrow(String datasetId) {
        if (datasetId == null || datasetId.isBlank()) {
            throw new BadRequestException("datasetId must not be blank");
        }
        List<DatasetRecordResponse> records = datasetService.getRecordsByDatasetId(datasetId);
        if (records == null || records.isEmpty()) {
            throw new ResourceNotFoundException("No records found for datasetId: " + datasetId);
        }
        return records;
    }

    private void writeHeaderRow(Workbook workbook, Sheet sheet, String[] headers) {
        CellStyle headerStyle = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        headerStyle.setFont(font);
        headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
    }

    private void autoSizeColumns(Sheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void setNumericOrBlankCell(Row row, int columnIndex, Number value) {
        Cell cell = row.createCell(columnIndex);
        if (value != null) {
            cell.setCellValue(value.doubleValue());
        } else {
            cell.setBlank();
        }
    }

    private void appendCsvRow(StringBuilder csv, Object... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                csv.append(',');
            }
            csv.append(escapeCsv(values[i]));
        }
        csv.append('\n');
    }

    private String protectFormula(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        if ("=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            return "'" + text;
        }
        return text;
    }

    private String escapeCsv(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        boolean needsQuotes = text.contains(",") || text.contains("\"")
                || text.contains("\n") || text.contains("\r");
        if (!needsQuotes) {
            return text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private String formatDate(java.time.LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DATE_FORMATTER) : "";
    }

    private String safeString(String value) {
        return value != null ? value : "";
    }
}
