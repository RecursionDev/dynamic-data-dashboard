package com.recursiondev.dashboard.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.exception.GlobalExceptionHandler;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.service.ExportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ExportControllerTest {

    private static final String EMAIL = "export-owner@example.com";



    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private ExportService exportService;

    @InjectMocks
    private ExportController exportController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(exportController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("GET /api/export/datasets/{id}/csv: Should download CSV attachment")
    void testExportDatasetCsv_Success() throws Exception {
        byte[] csvBytes = "ID,Dataset ID\n1,sales-q4\n".getBytes(StandardCharsets.UTF_8);
        when(exportService.exportDatasetToCsv("sales-q4", EMAIL)).thenReturn(csvBytes);
        when(exportService.sanitizeFileNamePart("sales-q4")).thenReturn("sales-q4");

        mockMvc.perform(get("/api/export/datasets/sales-q4/csv").principal(new UsernamePasswordAuthenticationToken(EMAIL, "N/A")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"dataset-sales-q4.csv\""))
                .andExpect(content().bytes(csvBytes));
    }

    @Test
    @DisplayName("GET /api/export/datasets/{id}/excel: Should download Excel attachment")
    void testExportDatasetExcel_Success() throws Exception {
        byte[] xlsxBytes = new byte[]{0x50, 0x4B, 0x03, 0x04};
        when(exportService.exportDatasetToExcel("sales-q4", EMAIL)).thenReturn(xlsxBytes);
        when(exportService.sanitizeFileNamePart("sales-q4")).thenReturn("sales-q4");

        mockMvc.perform(get("/api/export/datasets/sales-q4/excel").principal(new UsernamePasswordAuthenticationToken(EMAIL, "N/A")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE,
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"dataset-sales-q4.xlsx\""))
                .andExpect(content().bytes(xlsxBytes));
    }

    @Test
    @DisplayName("GET /api/export/datasets/{id}/csv: Should return 404 when dataset has no records")
    void testExportDatasetCsv_NotFound() throws Exception {
        when(exportService.exportDatasetToCsv("unknown", EMAIL))
                .thenThrow(new ResourceNotFoundException("No records found for datasetId: unknown"));

        mockMvc.perform(get("/api/export/datasets/unknown/csv").principal(new UsernamePasswordAuthenticationToken(EMAIL, "N/A")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No records found for datasetId: unknown"));
    }

    @Test
    @DisplayName("POST /api/export/query/csv: Should download aggregated query CSV")
    void testExportQueryCsv_Success() throws Exception {
        byte[] csvBytes = "Group Key,Value,Count\nNorth,100.0,2\n".getBytes(StandardCharsets.UTF_8);
        when(exportService.exportQueryResultsToCsv(any(DashboardQueryRequest.class), org.mockito.ArgumentMatchers.eq(EMAIL))).thenReturn(csvBytes);
        when(exportService.sanitizeFileNamePart("sales-q4")).thenReturn("sales-q4");

        DashboardQueryRequest request = new DashboardQueryRequest("sales-q4", "dimension", "metricValue", AggregationType.SUM);

        mockMvc.perform(post("/api/export/query/csv").principal(new UsernamePasswordAuthenticationToken(EMAIL, "N/A"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"query-sales-q4.csv\""))
                .andExpect(content().bytes(csvBytes));
    }

    @Test
    @DisplayName("POST /api/export/query/excel: Should return 400 Bad Request for invalid query payload")
    void testExportQueryExcel_ValidationError() throws Exception {
        DashboardQueryRequest invalidRequest = new DashboardQueryRequest();

        mockMvc.perform(post("/api/export/query/excel").principal(new UsernamePasswordAuthenticationToken(EMAIL, "N/A"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));
    }
}
