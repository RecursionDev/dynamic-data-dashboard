package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ExportService {

    private final DatasetRecordRepository recordRepository;
    private final DashboardQueryService queryService;
    private final AccessService accessService;

    public ExportService(
            DatasetRecordRepository recordRepository,
            DashboardQueryService queryService,
            AccessService accessService) {

        this.recordRepository = recordRepository;
        this.queryService = queryService;
        this.accessService = accessService;
    }

    // 1. Export raw dataset as CSV

    public byte[] exportDatasetCsv(
            Long workspaceId,
            String datasetId) {

        List<Object[]> rows =
                getDatasetRows(workspaceId, datasetId);

        return generateCsv(getDatasetHeaders(), rows);
    }

    // 2. Export raw dataset as Excel

    public byte[] exportDatasetExcel(
            Long workspaceId,
            String datasetId) {

        List<Object[]> rows =
                getDatasetRows(workspaceId, datasetId);

        return generateExcel(
                "Dataset",
                getDatasetHeaders(),
                rows
        );
    }

    // 3. Export aggregated dashboard data as CSV

    public byte[] exportDashboardCsv(
            DashboardQueryRequest request) {

        List<Object[]> rows = getDashboardRows(request);

        return generateCsv(getDashboardHeaders(), rows);
    }

    // 4. Export aggregated dashboard data as Excel

    public byte[] exportDashboardExcel(
            DashboardQueryRequest request) {

        List<Object[]> rows = getDashboardRows(request);

        return generateExcel(
                "Dashboard Metrics",
                getDashboardHeaders(),
                rows
        );
    }

    // Retrieve authorized dataset records

    private List<Object[]> getDatasetRows(
            Long workspaceId,
            String datasetId) {

        accessService.verifyWorkspaceAccess(workspaceId);

        List<DatasetRecord> records =
                recordRepository.findByDatasetIdAndWorkspaceId(
                        datasetId,
                        workspaceId
                );

        List<Object[]> rows = new ArrayList<>();

        for (DatasetRecord record : records) {

            rows.add(new Object[]{
                    record.getId(),
                    record.getDatasetId(),
                    record.getDimension(),
                    record.getMetricName(),
                    record.getMetricValue(),
                    record.getSecondaryDimension(),
                    record.getRecordDate(),
                    record.getCreatedAt()
            });
        }

        return rows;
    }

    // Retrieve dynamic aggregation results

    private List<Object[]> getDashboardRows(
            DashboardQueryRequest request) {

        // Query service performs workspace authorization

        List<MetricResult> results =
                queryService.executeQuery(request);

        List<Object[]> rows = new ArrayList<>();

        for (MetricResult result : results) {

            rows.add(new Object[]{
                    result.getGroupKey(),
                    result.getValue(),
                    result.getCount()
            });
        }

        return rows;
    }

    // Raw dataset column headers

    private String[] getDatasetHeaders() {

        return new String[]{
                "ID",
                "Dataset ID",
                "Dimension",
                "Metric Name",
                "Metric Value",
                "Secondary Dimension",
                "Record Date",
                "Created At"
        };
    }

    // Dashboard column headers

    private String[] getDashboardHeaders() {

        return new String[]{
                "Group",
                "Aggregated Value",
                "Record Count"
        };
    }

    // Generate CSV file

    private byte[] generateCsv(
            String[] headers,
            List<Object[]> rows) {

        StringBuilder csv = new StringBuilder();

        // UTF-8 BOM for Excel compatibility

        csv.append('\uFEFF');

        csv.append(String.join(",", headers))
                .append("\r\n");

        for (Object[] row : rows) {

            for (int i = 0; i < row.length; i++) {

                if (i > 0) {
                    csv.append(",");
                }

                csv.append(csvValue(row[i]));
            }

            csv.append("\r\n");
        }

        return csv.toString()
                .getBytes(StandardCharsets.UTF_8);
    }

    // Escape CSV values and prevent formula injection

    private String csvValue(Object value) {

        if (value == null) {
            return "";
        }

        if (value instanceof Number) {
            return value.toString();
        }

        String text = value.toString();

        String trimmed = text.stripLeading();

        if ((!trimmed.isEmpty()
                && "=+-@＝＋－＠".indexOf(
                trimmed.charAt(0)) >= 0)
                || text.startsWith("\t")
                || text.startsWith("\r")
                || text.startsWith("\n")) {

            text = "'" + text;
        }

        return "\"" +
                text.replace("\"", "\"\"") +
                "\"";
    }

    // Generate Excel file using Apache POI

    private byte[] generateExcel(
            String sheetName,
            String[] headers,
            List<Object[]> rows) {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet(sheetName);

            // Create header style

            CellStyle headerStyle =
                    workbook.createCellStyle();

            Font font = workbook.createFont();

            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());

            headerStyle.setFont(font);

            headerStyle.setFillForegroundColor(
                    IndexedColors.DARK_BLUE.getIndex());

            headerStyle.setFillPattern(
                    FillPatternType.SOLID_FOREGROUND);

            // Create header row

            Row headerRow = sheet.createRow(0);

            for (int i = 0; i < headers.length; i++) {

                Cell cell = headerRow.createCell(i);

                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Insert data rows

            int rowNumber = 1;

            for (Object[] values : rows) {

                Row row = sheet.createRow(rowNumber++);

                for (int i = 0; i < values.length; i++) {

                    Cell cell = row.createCell(i);

                    Object value = values[i];

                    if (value == null) {

                        cell.setBlank();

                    } else if (value instanceof Number number) {

                        cell.setCellValue(
                                number.doubleValue());

                    } else {

                        // Store text as text, not formulas

                        cell.setCellValue(value.toString());
                    }
                }
            }

            // Automatically adjust column widths

            for (int i = 0; i < headers.length; i++) {

                sheet.autoSizeColumn(i);

                int width = Math.min(
                        sheet.getColumnWidth(i) + 512,
                        15000
                );

                sheet.setColumnWidth(i, width);
            }

            // Keep header visible while scrolling

            sheet.createFreezePane(0, 1);

            workbook.write(output);

            return output.toByteArray();

        } catch (IOException exception) {

            throw new UncheckedIOException(
                    "Failed to generate Excel file",
                    exception
            );
        }
    }
}