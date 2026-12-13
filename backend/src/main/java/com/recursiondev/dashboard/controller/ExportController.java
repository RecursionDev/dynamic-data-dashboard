
package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.service.ExportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/exports")
public class ExportController {

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @GetMapping("/datasets/{datasetId}/csv")
    public ResponseEntity<byte[]> exportDatasetCsv(
            @PathVariable String datasetId) {

        byte[] csvData = exportService.exportDatasetCsv(datasetId);

        String safeDatasetId = datasetId.replaceAll(
                "[^a-zA-Z0-9._-]", "_"
        );

        String fileName = "dataset-" + safeDatasetId + ".csv";

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(
                new MediaType("text", "csv", StandardCharsets.UTF_8)
        );

        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(fileName, StandardCharsets.UTF_8)
                        .build()
        );

        headers.setContentLength(csvData.length);

        return ResponseEntity.ok()
                .headers(headers)
                .body(csvData);
    }
}
