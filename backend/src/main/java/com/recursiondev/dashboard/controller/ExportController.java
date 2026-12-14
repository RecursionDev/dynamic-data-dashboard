package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.service.ExportService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@Validated
@RequestMapping("/api/exports")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class ExportController {

    private final ExportService exportService;

    private static final MediaType CSV_TYPE =
            new MediaType(
                    "text",
                    "csv",
                    StandardCharsets.UTF_8
            );

    private static final MediaType EXCEL_TYPE =
            MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument"
                            + ".spreadsheetml.sheet"
            );

    public ExportController(
            ExportService exportService) {

        this.exportService = exportService;
    }

    // 1. Download raw dataset CSV

    @GetMapping("/datasets/{datasetId}/csv")
    public ResponseEntity<byte[]> exportDatasetCsv(

            @PathVariable
            @NotBlank
            @Size(max = 100)
            String datasetId,

            @RequestParam
            @Positive
            Long workspaceId) {

        byte[] data = exportService.exportDatasetCsv(
                workspaceId,
                datasetId
        );

        return downloadFile(
                data,
                "dataset-" + safeName(datasetId) + ".csv",
                CSV_TYPE
        );
    }

    // 2. Download raw dataset Excel

    @GetMapping("/datasets/{datasetId}/excel")
    public ResponseEntity<byte[]> exportDatasetExcel(

            @PathVariable
            @NotBlank
            @Size(max = 100)
            String datasetId,

            @RequestParam
            @Positive
            Long workspaceId) {

        byte[] data = exportService.exportDatasetExcel(
                workspaceId,
                datasetId
        );

        return downloadFile(
                data,
                "dataset-" + safeName(datasetId) + ".xlsx",
                EXCEL_TYPE
        );
    }

    // 3. Download aggregated dashboard CSV

    @PostMapping("/dashboard/csv")
    public ResponseEntity<byte[]> exportDashboardCsv(
            @Valid @RequestBody DashboardQueryRequest request) {

        byte[] data =
                exportService.exportDashboardCsv(request);

        return downloadFile(
                data,
                "dashboard-" +
                        safeName(request.getDatasetId()) +
                        ".csv",
                CSV_TYPE
        );
    }

    // 4. Download aggregated dashboard Excel

    @PostMapping("/dashboard/excel")
    public ResponseEntity<byte[]> exportDashboardExcel(
            @Valid @RequestBody DashboardQueryRequest request) {

        byte[] data =
                exportService.exportDashboardExcel(request);

        return downloadFile(
                data,
                "dashboard-" +
                        safeName(request.getDatasetId()) +
                        ".xlsx",
                EXCEL_TYPE
        );
    }

    // Generate downloadable HTTP response

    private ResponseEntity<byte[]> downloadFile(
            byte[] data,
            String fileName,
            MediaType mediaType) {

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(mediaType);

        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(
                                fileName,
                                StandardCharsets.UTF_8
                        )
                        .build()
        );

        headers.setContentLength(data.length);

        headers.setCacheControl("no-store");

        return ResponseEntity.ok()
                .headers(headers)
                .body(data);
    }

    // Prevent unsafe file names

    private String safeName(String name) {

        return name.replaceAll(
                "[^a-zA-Z0-9._-]",
                "_"
        );
    }
}