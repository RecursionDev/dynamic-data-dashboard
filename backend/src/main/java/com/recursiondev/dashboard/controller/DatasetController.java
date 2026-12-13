package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.service.DatasetService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/datasets")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class DatasetController {

    private final DatasetService datasetService;

    public DatasetController(DatasetService datasetService) {
        this.datasetService = datasetService;
    }

    // Create a single dataset record

    @PostMapping("/records")
    public ResponseEntity<ApiResponse<DatasetRecordResponse>>
    createRecord(
            @Valid @RequestBody DatasetRecordRequest request) {

        DatasetRecordResponse response =
                datasetService.createRecord(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Record created successfully",
                        response
                ));
    }

    // Create multiple dataset records

    @PostMapping("/records/bulk")
    public ResponseEntity<ApiResponse<List<DatasetRecordResponse>>>
    createRecordsBulk(
            @RequestBody @NotEmpty
            List<@NotNull @Valid DatasetRecordRequest> requests) {

        List<DatasetRecordResponse> responses =
                datasetService.createRecordsBulk(requests);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Records created successfully",
                        responses
                ));
    }

    // Get all records belonging to a dataset

    @GetMapping("/{datasetId}/records")
    public ResponseEntity<ApiResponse<List<DatasetRecordResponse>>>
    getRecords(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId) {

        List<DatasetRecordResponse> responses =
                datasetService.getRecordsByDatasetId(
                        datasetId, workspaceId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Records retrieved successfully",
                        responses
                )
        );
    }

    // Count records in a dataset

    @GetMapping("/{datasetId}/count")
    public ResponseEntity<ApiResponse<Long>> countRecords(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId) {

        long count = datasetService.countRecords(
                datasetId, workspaceId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Record count retrieved successfully",
                        count
                )
        );
    }

    // Delete an entire dataset

    @DeleteMapping("/{datasetId}")
    public ResponseEntity<ApiResponse<Void>> deleteDataset(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId) {

        datasetService.deleteDataset(
                datasetId, workspaceId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Dataset deleted successfully",
                        null
                )
        );
    }

    // Get all dataset IDs

    @GetMapping
    public ResponseEntity<ApiResponse<List<String>>>
    getAllDatasetIds(
            @RequestParam @Positive Long workspaceId) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Dataset IDs retrieved successfully",
                        datasetService.getAllDatasetIds(
                                workspaceId)
                )
        );
    }

    // Delete an individual record

    @DeleteMapping("/records/{recordId}")
    public ResponseEntity<ApiResponse<Void>> deleteRecord(
            @PathVariable Long recordId,
            @RequestParam @Positive Long workspaceId) {

        datasetService.deleteRecord(
                recordId, workspaceId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Record deleted successfully",
                        null
                )
        );
    }

    // Get records sorted by date

    @GetMapping("/{datasetId}/records/sorted")
    public ResponseEntity<List<DatasetRecord>>
    getRecordsSortedByDate(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId) {

        List<DatasetRecord> records =
                datasetService.getRecordsSortedByDate(
                        datasetId, workspaceId);

        return ResponseEntity.ok(records);
    }
}