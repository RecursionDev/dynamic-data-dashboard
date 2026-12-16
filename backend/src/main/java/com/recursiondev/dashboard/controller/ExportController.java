package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.service.ExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/export")
@Tag(name = "Export", description = "Export datasets and dashboard query results to CSV and Excel")
public class ExportController {

    private static final MediaType CSV_MEDIA_TYPE =
            new MediaType("text", "csv", StandardCharsets.UTF_8);

    private static final MediaType EXCEL_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @GetMapping("/datasets/{datasetId}/csv")
    @Operation(summary = "Export dataset records to CSV")
    public ResponseEntity<byte[]> exportDatasetCsv(
            @PathVariable String datasetId, Authentication authentication) {
        byte[] content = exportService.exportDatasetToCsv(datasetId, authentication.getName());
        String filename = "dataset-" + exportService.sanitizeFileNamePart(datasetId) + ".csv";
        return buildDownloadResponse(content, CSV_MEDIA_TYPE, filename);
    }

    @GetMapping("/datasets/{datasetId}/excel")
    @Operation(summary = "Export dataset records to Excel (.xlsx)")
    public ResponseEntity<byte[]> exportDatasetExcel(
            @PathVariable String datasetId, Authentication authentication) {
        byte[] content = exportService.exportDatasetToExcel(datasetId, authentication.getName());
        String filename = "dataset-" + exportService.sanitizeFileNamePart(datasetId) + ".xlsx";
        return buildDownloadResponse(content, EXCEL_MEDIA_TYPE, filename);
    }

    @PostMapping("/query/csv")
    @Operation(summary = "Export dynamic query aggregation results to CSV")
    public ResponseEntity<byte[]> exportQueryCsv(
            @Valid @RequestBody DashboardQueryRequest request, Authentication authentication) {
        byte[] content = exportService.exportQueryResultsToCsv(request, authentication.getName());
        String filename = "query-" + exportService.sanitizeFileNamePart(request.getDatasetId()) + ".csv";
        return buildDownloadResponse(content, CSV_MEDIA_TYPE, filename);
    }

    @PostMapping("/query/excel")
    @Operation(summary = "Export dynamic query aggregation results to Excel (.xlsx)")
    public ResponseEntity<byte[]> exportQueryExcel(
            @Valid @RequestBody DashboardQueryRequest request, Authentication authentication) {
        byte[] content = exportService.exportQueryResultsToExcel(request, authentication.getName());
        String filename = "query-" + exportService.sanitizeFileNamePart(request.getDatasetId()) + ".xlsx";
        return buildDownloadResponse(content, EXCEL_MEDIA_TYPE, filename);
    }

    private ResponseEntity<byte[]> buildDownloadResponse(
            byte[] content, MediaType mediaType, String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(filename).build());
        headers.setContentLength(content.length);
        return ResponseEntity.ok().headers(headers).body(content);
    }
}
