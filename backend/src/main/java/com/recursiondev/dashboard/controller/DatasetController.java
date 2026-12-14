package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.ApiResponse;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.dto.response.DatasetSchemaResponse;
import com.recursiondev.dashboard.dto.response.DatasetSummaryResponse;
import com.recursiondev.dashboard.dto.response.PagedResponse;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.service.DatasetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/datasets")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
@Tag(name = "Datasets", description = "Workspace-scoped dataset record management, CSV import, schema discovery, and summaries")
@SecurityRequirement(name = "bearerAuth")
public class DatasetController {

    private final DatasetService datasetService;

    public DatasetController(DatasetService datasetService) {
        this.datasetService = datasetService;
    }

    @PostMapping("/records")
    @Operation(summary = "Create a single dataset record within a workspace")
    public ResponseEntity<ApiResponse<DatasetRecordResponse>> createRecord(
            @Valid @RequestBody DatasetRecordRequest request
    ) {
        DatasetRecordResponse response = datasetService.createRecord(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Record created successfully", response));
    }

    @PostMapping("/records/bulk")
    @Operation(summary = "Bulk insert multiple dataset records within a workspace")
    public ResponseEntity<ApiResponse<List<DatasetRecordResponse>>> createRecordsBulk(
            @RequestBody @NotEmpty List<@NotNull @Valid DatasetRecordRequest> requests
    ) {
        List<DatasetRecordResponse> responses = datasetService.createRecordsBulk(requests);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Records created successfully", responses));
    }

    @PostMapping(value = "/{datasetId}/import-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Import dataset records from an uploaded CSV file")
    public ResponseEntity<ApiResponse<List<DatasetRecordResponse>>> importCsv(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId,
            @RequestParam("file") MultipartFile file
    ) {
        List<DatasetRecordResponse> responses = datasetService.importCsv(datasetId, workspaceId, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("CSV imported successfully", responses));
    }

    @GetMapping
    @Operation(summary = "List all distinct dataset IDs in a workspace")
    public ResponseEntity<ApiResponse<List<String>>> getAllDatasetIds(
            @RequestParam @Positive Long workspaceId
    ) {
        return ResponseEntity.ok(
                ApiResponse.success("Dataset IDs retrieved successfully", datasetService.getAllDatasetIds(workspaceId))
        );
    }

    @GetMapping("/summaries")
    @Operation(summary = "List summary statistics for all datasets in a workspace")
    public ResponseEntity<ApiResponse<List<DatasetSummaryResponse>>> getDatasetSummaries(
            @RequestParam @Positive Long workspaceId
    ) {
        return ResponseEntity.ok(
                ApiResponse.success("Dataset summaries retrieved successfully", datasetService.getDatasetSummaries(workspaceId))
        );
    }

    @GetMapping("/{datasetId}/schema")
    @Operation(summary = "Retrieve distinct dimensions, metric names, and secondary dimensions for a dataset")
    public ResponseEntity<ApiResponse<DatasetSchemaResponse>> getDatasetSchema(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId
    ) {
        DatasetSchemaResponse schema = datasetService.getDatasetSchema(datasetId, workspaceId);
        return ResponseEntity.ok(ApiResponse.success("Dataset schema retrieved successfully", schema));
    }

    @GetMapping("/{datasetId}/records")
    @Operation(summary = "Get all records belonging to a workspace dataset")
    public ResponseEntity<ApiResponse<List<DatasetRecordResponse>>> getRecords(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId
    ) {
        List<DatasetRecordResponse> responses = datasetService.getRecordsByDatasetId(datasetId, workspaceId);
        return ResponseEntity.ok(ApiResponse.success("Records retrieved successfully", responses));
    }

    @GetMapping("/{datasetId}/records/paged")
    @Operation(summary = "Get paginated and searchable records for a workspace dataset")
    public ResponseEntity<ApiResponse<PagedResponse<DatasetRecordResponse>>> getRecordsPaged(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PagedResponse<DatasetRecordResponse> paged = datasetService.getRecordsByDatasetIdPaged(
                datasetId, workspaceId, search, page, size
        );
        return ResponseEntity.ok(ApiResponse.success("Paged records retrieved successfully", paged));
    }

    @GetMapping("/{datasetId}/records/sorted")
    @Operation(summary = "Get workspace dataset records sorted by recordDate descending")
    public ResponseEntity<List<DatasetRecord>> getRecordsSortedByDate(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId
    ) {
        return ResponseEntity.ok(datasetService.getRecordsSortedByDate(datasetId, workspaceId));
    }

    @GetMapping("/{datasetId}/count")
    @Operation(summary = "Count records belonging to a workspace dataset")
    public ResponseEntity<ApiResponse<Long>> countRecords(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId
    ) {
        long count = datasetService.countRecords(datasetId, workspaceId);
        return ResponseEntity.ok(ApiResponse.success("Record count retrieved successfully", count));
    }

    @DeleteMapping("/{datasetId}")
    @Operation(summary = "Delete an entire dataset within a workspace")
    public ResponseEntity<ApiResponse<Void>> deleteDataset(
            @PathVariable String datasetId,
            @RequestParam @Positive Long workspaceId
    ) {
        datasetService.deleteDataset(datasetId, workspaceId);
        return ResponseEntity.ok(ApiResponse.success("Dataset deleted successfully", null));
    }

    @DeleteMapping("/records/{recordId}")
    @Operation(summary = "Delete an individual dataset record within a workspace")
    public ResponseEntity<ApiResponse<Void>> deleteRecord(
            @PathVariable Long recordId,
            @RequestParam @Positive Long workspaceId
    ) {
        datasetService.deleteRecord(recordId, workspaceId);
        return ResponseEntity.ok(ApiResponse.success("Record deleted successfully", null));
    }
}
