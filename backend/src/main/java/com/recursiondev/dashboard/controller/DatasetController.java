
package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.service.DatasetService;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.HttpStatus;
import com.recursiondev.dashboard.entity.DatasetRecord;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/datasets")
public class DatasetController {

    private final DatasetService datasetService;

    public DatasetController(DatasetService datasetService) {
        this.datasetService = datasetService;
    }

    // Create a single dataset record
    @PostMapping("/records")
    public ResponseEntity<ApiResponse<DatasetRecordResponse>> createRecord(
            @Valid @RequestBody DatasetRecordRequest request
    ) {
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
    public ResponseEntity<ApiResponse<List<DatasetRecordResponse>>> createRecordsBulk(
            @Valid @RequestBody List<DatasetRecordRequest> requests
    ) {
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
    public ResponseEntity<ApiResponse<List<DatasetRecordResponse>>> getRecords(
            @PathVariable String datasetId
    ) {
        List<DatasetRecordResponse> responses =
                datasetService.getRecordsByDatasetId(datasetId);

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
            @PathVariable String datasetId
    ) {
        long count = datasetService.countRecords(datasetId);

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
            @PathVariable String datasetId
    ) {
        datasetService.deleteDataset(datasetId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Dataset deleted successfully",
                        null
                )
        );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<String>>> getAllDatasetIds() {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Dataset IDs retrieved successfully",
                        datasetService.getAllDatasetIds()
                )
        );
    }

    @DeleteMapping("/records/{recordId}")
    public ResponseEntity<ApiResponse<Void>> deleteRecord(
            @PathVariable Long recordId
    ) {
        datasetService.deleteRecord(recordId);

        return ResponseEntity.ok(
                ApiResponse.success("Record deleted successfully", null)
        );
    }

    @GetMapping("/{datasetId}/records/sorted")
    public ResponseEntity<List<DatasetRecord>> getRecordsSortedByDate(
            @PathVariable String datasetId) {

        List<DatasetRecord> records =
                datasetService.getRecordsSortedByDate(datasetId);

        return ResponseEntity.ok(records);
    }

}
