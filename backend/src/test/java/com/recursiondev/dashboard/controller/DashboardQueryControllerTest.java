package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.request.DashboardQueryRequest;
import com.recursiondev.dashboard.dto.response.MetricResult;
import com.recursiondev.dashboard.exception.BadRequestException;
import com.recursiondev.dashboard.exception.GlobalExceptionHandler;
import com.recursiondev.dashboard.service.DashboardQueryService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DashboardQueryControllerTest {

    private MockMvc mockMvc;

    private DashboardQueryService queryService;

    private static final String VALID_REQUEST = """
            {
                "workspaceId": 1,
                "datasetId": "sales2026",
                "groupByField": "dimension",
                "metricField": "metricValue",
                "aggregationType": "SUM"
            }
            """;

    @BeforeEach
    void setUp() {

        queryService = mock(DashboardQueryService.class);

        DashboardQueryController controller =
                new DashboardQueryController(queryService);

        LocalValidatorFactoryBean validator =
                new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(
                        new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    // Test 1: Successful dynamic query

    @Test
    void testExecuteQuery() throws Exception {

        when(queryService.executeQuery(
                any(DashboardQueryRequest.class)))
                .thenReturn(List.of(
                        new MetricResult(
                                "North", 50000.0, 2L)
                ));

        mockMvc.perform(
                        post("/api/dashboards/query")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(VALID_REQUEST)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$[0].groupKey")
                                .value("North")
                )
                .andExpect(
                        jsonPath("$[0].value")
                                .value(50000.0)
                );
    }

    // Test 2: Missing workspace ID

    @Test
    void testMissingWorkspace() throws Exception {

        String body = """
                {
                    "datasetId": "sales2026",
                    "aggregationType": "SUM"
                }
                """;

        mockMvc.perform(
                        post("/api/dashboards/query")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(body)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(queryService);
    }

    // Test 3: Invalid aggregation

    @Test
    void testInvalidAggregation() throws Exception {

        String body = """
                {
                    "workspaceId": 1,
                    "datasetId": "sales2026",
                    "aggregationType": "INVALID"
                }
                """;

        mockMvc.perform(
                        post("/api/dashboards/query")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(body)
                )
                .andExpect(status().isBadRequest());
    }

    // Test 4: Service validation failure

    @Test
    void testInvalidQueryField() throws Exception {

        when(queryService.executeQuery(
                any(DashboardQueryRequest.class)))
                .thenThrow(
                        new BadRequestException(
                                "Invalid query field")
                );

        mockMvc.perform(
                        post("/api/dashboards/query")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(VALID_REQUEST)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.message")
                                .value("Invalid query field")
                );
    }

    // Test 5: Workspace access denied

    @Test
    void testAccessDenied() throws Exception {

        when(queryService.executeQuery(
                any(DashboardQueryRequest.class)))
                .thenThrow(
                        new AccessDeniedException(
                                "Access denied")
                );

        mockMvc.perform(
                        post("/api/dashboards/query")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(VALID_REQUEST)
                )
                .andExpect(status().isForbidden());
    }

    // Test 6: Allowed query fields

    @Test
    void testGetAllowedFields() throws Exception {

        when(queryService.getAllowedFields())
                .thenReturn(Map.of(
                        "allowedGroupFields",
                        List.of("dimension"),

                        "allowedMetricFields",
                        List.of("metricValue")
                ));

        mockMvc.perform(
                        get("/api/dashboards/query/allowed-fields")
                )
                .andExpect(status().isOk());

        verify(queryService).getAllowedFields();
    }
}