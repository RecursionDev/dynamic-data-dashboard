package com.recursiondev.dashboard.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recursiondev.dashboard.dto.request.*;
import com.recursiondev.dashboard.enums.AggregationType;
import com.recursiondev.dashboard.enums.WidgetType;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnalyticsPipelineIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void clearCaches() {
        for (String name : cacheManager.getCacheNames()) {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        }
    }

    @Test
    @DisplayName("End-to-end Member 3 pipeline: auth -> workspace -> CSV import -> schema & paged read -> query -> metrics -> dashboard & widget data -> CSV/Excel export")
    void testCompleteAnalyticsPipeline() throws Exception {
        SignupRequest signup = new SignupRequest("Member Three", "member3.pipeline@axlero.com", "Pipeline@123");
        MvcResult authRes = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signup)))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(authRes.getResponse().getContentAsString()).get("token").asText();
        String bearer = "Bearer " + token;

        WorkspaceRequest workspaceRequest = new WorkspaceRequest();
        workspaceRequest.setName("Analytics Workspace");
        workspaceRequest.setDescription("Pipeline integration workspace");
        MvcResult wsRes = mockMvc.perform(post("/api/workspaces")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workspaceRequest)))
                .andExpect(status().isOk())
                .andReturn();
        long workspaceId = objectMapper.readTree(wsRes.getResponse().getContentAsString()).get("id").asLong();

        DashboardRequest dashboardRequest = new DashboardRequest();
        dashboardRequest.setTitle("Pipeline Dashboard");
        dashboardRequest.setDescription("End-to-end dashboard");
        MvcResult dashRes = mockMvc.perform(post("/api/dashboards/workspace/" + workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dashboardRequest)))
                .andExpect(status().isOk())
                .andReturn();
        long dashboardId = objectMapper.readTree(dashRes.getResponse().getContentAsString()).get("id").asLong();

        String csvPayload = """
                dimension,metricName,metricValue,secondaryDimension
                North,revenue,1200.0,Q4
                North,revenue,800.0,Q4
                South,revenue,1500.0,Q4
                """;
        MockMultipartFile csvFile = new MockMultipartFile(
                "file", "pipeline.csv", "text/csv", csvPayload.getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/datasets/pipeline-q4/import-csv")
                        .file(csvFile)
                        .param("workspaceId", String.valueOf(workspaceId))
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.length()").value(3));

        mockMvc.perform(get("/api/datasets/pipeline-q4/schema")
                        .param("workspaceId", String.valueOf(workspaceId))
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordCount").value(3))
                .andExpect(jsonPath("$.data.dimensions[0]").value("North"))
                .andExpect(jsonPath("$.data.metricNames[0]").value("revenue"));

        mockMvc.perform(get("/api/datasets/pipeline-q4/records/paged")
                        .param("workspaceId", String.valueOf(workspaceId))
                        .param("search", "North")
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        DashboardQueryRequest queryRequest = new DashboardQueryRequest(
                "pipeline-q4", "dimension", "metricValue", AggregationType.SUM
        );
        queryRequest.setWorkspaceId(workspaceId);

        mockMvc.perform(post("/api/dashboards/query")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(queryRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].groupKey").value("North"))
                .andExpect(jsonPath("$[0].value").value(2000.0));

        mockMvc.perform(post("/api/metrics")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(queryRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        WidgetRequest widgetRequest = new WidgetRequest(
                "Revenue Split", WidgetType.BAR_CHART, dashboardId, "pipeline-q4", "dimension", "metricValue", AggregationType.SUM
        );
        MvcResult widgetRes = mockMvc.perform(post("/api/widgets")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(widgetRequest)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode widgetJson = objectMapper.readTree(widgetRes.getResponse().getContentAsString());
        long widgetId = widgetJson.get("data").get("id").asLong();

        mockMvc.perform(get("/api/widgets/" + widgetId + "/data")
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].groupKey").value("North"))
                .andExpect(jsonPath("$.data[0].value").value(2000.0));

        MvcResult csvExport = mockMvc.perform(get("/api/exports/datasets/pipeline-q4/csv")
                        .param("workspaceId", String.valueOf(workspaceId))
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andReturn();
        String exportedCsv = csvExport.getResponse().getContentAsString();
        assertTrue(exportedCsv.contains("North"));
        assertTrue(exportedCsv.contains("1500.0"));

        MvcResult excelExport = mockMvc.perform(get("/api/exports/datasets/pipeline-q4/excel")
                        .param("workspaceId", String.valueOf(workspaceId))
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andReturn();
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(excelExport.getResponse().getContentAsByteArray()))) {
            assertEquals(4, wb.getSheetAt(0).getPhysicalNumberOfRows());
        }

        // Verify POST /api/datasets/records persists new data with JWT role auth & evicts query cache
        DatasetRecordRequest extraRecord = new DatasetRecordRequest("pipeline-q4", "North", "revenue", 500.0);
        extraRecord.setWorkspaceId(workspaceId);
        extraRecord.setRecordDate(LocalDateTime.of(2026, 10, 15, 12, 0));

        mockMvc.perform(post("/api/datasets/records")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(extraRecord)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.metricValue").value(500.0));

        mockMvc.perform(post("/api/dashboards/query")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(queryRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].groupKey").value("North"))
                .andExpect(jsonPath("$[0].value").value(2500.0));

        DashboardQueryRequest datedQuery = new DashboardQueryRequest(
                "pipeline-q4", "dimension", "metricValue", AggregationType.SUM
        );
        datedQuery.setWorkspaceId(workspaceId);
        datedQuery.setStartDate(LocalDateTime.of(2026, 10, 1, 0, 0));
        datedQuery.setEndDate(LocalDateTime.of(2026, 10, 31, 23, 59));

        mockMvc.perform(post("/api/dashboards/query")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(datedQuery)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].groupKey").value("North"))
                .andExpect(jsonPath("$[0].value").value(500.0));
    }
}
