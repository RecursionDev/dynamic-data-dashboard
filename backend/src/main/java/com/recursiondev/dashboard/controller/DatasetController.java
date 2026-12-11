package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.dto.response.DatasetSchemaResponse;
import com.recursiondev.dashboard.dto.response.DatasetSummaryResponse;
import com.recursiondev.dashboard.dto.response.PagedResponse;
import com.recursiondev.dashboard.service.DatasetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/datasets")
@Tag(name = "Datasets", description = "Manage dataset records, summaries, and CSV imports")
@SecurityRequirement(name = "bearerAuth")
public class DatasetController {

    private final DatasetService datasetService;

    public DatasetController(DatasetService datasetService) {
        this.datasetService = datasetService;
    }

    @GetMapping
    @Operation(summary = "List summary statistics for all uploaded datasets")
    public ResponseEntity<ApiResponse<List<DatasetSummaryResponse>>> getDatasetSummaries() {
        List<DatasetSummaryResponse> summaries = datasetService.getDatasetSummaries();
        return ResponseEntity.ok(ApiResponse.success("Dataset summaries retrieved successfully", summaries));
    }

    @GetMapping("/ids")
    @Operation(summary = "List all distinct dataset IDs")
    public ResponseEntity<ApiResponse<List<String>>> getAllDatasetIds() {
        return ResponseEntity.ok(
                ApiResponse.success("Dataset IDs retrieved successfully", datasetService.getAllDatasetIds())
        );
    }

    @GetMapping("/{datasetId}/schema")
    @Operation(summary = "Retrieve distinct dimensions, metric names, and secondary dimensions for a dataset")
    public ResponseEntity<ApiResponse<DatasetSchemaResponse>> getDatasetSchema(
            @PathVariable String datasetId
    ) {
        DatasetSchemaResponse schema = datasetService.getDatasetSchema(datasetId);
        return ResponseEntity.ok(ApiResponse.success("Dataset schema retrieved successfully", schema));
    }

    @PostMapping("/records")
    @Operation(summary = "Create a single dataset record")
    public ResponseEntity<ApiResponse<DatasetRecordResponse>> createRecord(
            @Valid @RequestBody DatasetRecordRequest request
    ) {
        DatasetRecordResponse response = datasetService.createRecord(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Record created successfully", response));
    }

    @PostMapping("/records/bulk")
    @Operation(summary = "Bulk insert multiple dataset records")
    public ResponseEntity<ApiResponse<List<DatasetRecordResponse>>> createRecordsBulk(
            @Valid @RequestBody List<DatasetRecordRequest> requests
    ) {
        List<DatasetRecordResponse> responses = datasetService.createRecordsBulk(requests);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Records created successfully", responses));
    }

    @PostMapping(value = "/{datasetId}/import-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Import dataset records from an uploaded CSV file")
    public ResponseEntity<ApiResponse<List<DatasetRecordResponse>>> importCsv(
            @PathVariable String datasetId,
            @RequestParam("file") MultipartFile file
    ) {
        List<DatasetRecordResponse> responses = datasetService.importCsv(datasetId, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("CSV imported successfully", responses));
    }

    @GetMapping("/{datasetId}/records")
    @Operation(summary = "Get all records belonging to a dataset")
    public ResponseEntity<ApiResponse<List<DatasetRecordResponse>>> getRecords(
            @PathVariable String datasetId
    ) {
        List<DatasetRecordResponse> responses = datasetService.getRecordsByDatasetId(datasetId);
        return ResponseEntity.ok(ApiResponse.success("Records retrieved successfully", responses));
    }

    @GetMapping("/{datasetId}/records/paged")
    @Operation(summary = "Get paginated and optionally filtered records for a dataset")
    public ResponseEntity<ApiResponse<PagedResponse<DatasetRecordResponse>>> getRecordsPaged(
            @PathVariable String datasetId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PagedResponse<DatasetRecordResponse> paged = datasetService.getRecordsByDatasetIdPaged(datasetId, search, page, size);
        return ResponseEntity.ok(ApiResponse.success("Paged records retrieved successfully", paged));
    }

    @GetMapping("/{datasetId}/count")
    @Operation(summary = "Get record count for a dataset")
    public ResponseEntity<ApiResponse<Long>> countRecords(
            @PathVariable String datasetId
    ) {
        long count = datasetService.countRecords(datasetId);
        return ResponseEntity.ok(ApiResponse.success("Record count retrieved successfully", count));
    }

    @DeleteMapping("/{datasetId}")
    @Operation(summary = "Delete all records for a dataset")
    public ResponseEntity<ApiResponse<Void>> deleteDataset(
            @PathVariable String datasetId
    ) {
        datasetService.deleteDataset(datasetId);
        return ResponseEntity.ok(ApiResponse.success("Dataset deleted successfully", null));
    }
}
