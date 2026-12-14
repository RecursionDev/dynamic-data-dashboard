package com.recursiondev.dashboard.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.dto.response.DatasetSchemaResponse;
import com.recursiondev.dashboard.dto.response.DatasetSummaryResponse;
import com.recursiondev.dashboard.dto.response.PagedResponse;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.GlobalExceptionHandler;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.service.DatasetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class DatasetControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private DatasetService datasetService;

    @InjectMocks
    private DatasetController datasetController;

    private DatasetRecordResponse sampleRecord;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(datasetController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
        sampleRecord = new DatasetRecordResponse(
                1L, "sales-q4", "North", "revenue", 1250.0, "Q4",
                LocalDateTime.now(), LocalDateTime.now()
        );
    }

    @Test
    @DisplayName("GET /api/datasets/summaries: Should return workspace dataset summaries")
    void testGetDatasetSummaries() throws Exception {
        when(datasetService.getDatasetSummaries(1L)).thenReturn(List.of(
                new DatasetSummaryResponse("sales-q4", 10L, 12500.0)
        ));

        mockMvc.perform(get("/api/datasets/summaries").param("workspaceId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].datasetId").value("sales-q4"))
                .andExpect(jsonPath("$.data[0].recordCount").value(10));
    }

    @Test
    @DisplayName("GET /api/datasets: Should return distinct dataset IDs")
    void testGetAllDatasetIds() throws Exception {
        when(datasetService.getAllDatasetIds(1L)).thenReturn(List.of("sales-q4", "users-2026"));

        mockMvc.perform(get("/api/datasets").param("workspaceId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0]").value("sales-q4"));
    }

    @Test
    @DisplayName("GET /api/datasets/{id}/schema: Returns distinct schema fields or 404")
    void testGetDatasetSchema() throws Exception {
        DatasetSchemaResponse schema = new DatasetSchemaResponse(
                "sales-q4", 3L, List.of("North", "South"), List.of("revenue"), List.of("Q4")
        );
        when(datasetService.getDatasetSchema("sales-q4", 1L)).thenReturn(schema);
        when(datasetService.getDatasetSchema("missing", 1L))
                .thenThrow(new ResourceNotFoundException("Dataset not found with id: missing"));

        mockMvc.perform(get("/api/datasets/sales-q4/schema").param("workspaceId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dimensions.length()").value(2))
                .andExpect(jsonPath("$.data.metricNames[0]").value("revenue"));

        mockMvc.perform(get("/api/datasets/missing/schema").param("workspaceId", "1"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/datasets/records: Should create record with 201 Created")
    void testCreateRecord() throws Exception {
        DatasetRecordRequest request = new DatasetRecordRequest("sales-q4", "North", "revenue", 1250.0);
        request.setWorkspaceId(1L);
        when(datasetService.createRecord(any(DatasetRecordRequest.class))).thenReturn(sampleRecord);

        mockMvc.perform(post("/api/datasets/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.dimension").value("North"));
    }

    @Test
    @DisplayName("POST /api/datasets/{id}/import-csv: Should import uploaded CSV and return 201 Created")
    void testImportCsv() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "sales.csv", "text/csv",
                "dimension,metricName,metricValue\nNorth,revenue,1250\n".getBytes(StandardCharsets.UTF_8)
        );
        when(datasetService.importCsv(eq("sales-q4"), eq(1L), any())).thenReturn(List.of(sampleRecord));

        mockMvc.perform(multipart("/api/datasets/sales-q4/import-csv")
                        .file(file)
                        .param("workspaceId", "1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("CSV imported successfully"))
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    @DisplayName("POST /api/datasets/{id}/import-csv: Should return 400 Bad Request for invalid CSV")
    void testImportCsvInvalid() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "bad.csv", "text/csv", new byte[0]);
        when(datasetService.importCsv(eq("sales-q4"), eq(1L), any()))
                .thenThrow(new BadRequestException("CSV file must not be empty"));

        mockMvc.perform(multipart("/api/datasets/sales-q4/import-csv")
                        .file(file)
                        .param("workspaceId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("CSV file must not be empty"));
    }

    @Test
    @DisplayName("GET /api/datasets/{id}/records, paged, count & DELETE: Should return expected responses")
    void testGetCountAndDelete() throws Exception {
        when(datasetService.getRecordsByDatasetId("sales-q4", 1L)).thenReturn(List.of(sampleRecord));
        when(datasetService.countRecords("sales-q4", 1L)).thenReturn(1L);
        doNothing().when(datasetService).deleteDataset("sales-q4", 1L);

        mockMvc.perform(get("/api/datasets/sales-q4/records").param("workspaceId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        PagedResponse<DatasetRecordResponse> paged = new PagedResponse<>(List.of(sampleRecord), 0, 10, 1L, 1, true);
        when(datasetService.getRecordsByDatasetIdPaged("sales-q4", 1L, "North", 0, 10)).thenReturn(paged);

        mockMvc.perform(get("/api/datasets/sales-q4/records/paged")
                        .param("workspaceId", "1")
                        .param("search", "North")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].dimension").value("North"));

        mockMvc.perform(get("/api/datasets/sales-q4/count").param("workspaceId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(1));

        mockMvc.perform(delete("/api/datasets/sales-q4").param("workspaceId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Dataset deleted successfully"));
    }
}
