package com.recursiondev.dashboard.config;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;

import org.springdoc.core.customizers.OperationCustomizer;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

@Configuration
public class SwaggerOperationConfig {

    private static final Map<String, String> CONTROLLER_TAGS =
            Map.of(
                    "AuthController",
                    "01. Authentication",

                    "WorkspaceController",
                    "02. Workspace Management",

                    "DashboardController",
                    "03. Dashboard Management",

                    "WidgetController",
                    "04. Widget Management",

                    "DatasetController",
                    "05. Dataset Management",

                    "DashboardQueryController",
                    "06. Dynamic Query Engine",

                    "MetricController",
                    "07. Metric Management",

                    "ExportController",
                    "08. Export Management"
            );

    private static final Map<String, String> SUMMARIES =
            Map.ofEntries(
                    Map.entry(
                            "executeQuery",
                            "Execute dynamic aggregation"),

                    Map.entry(
                            "getAllowedFields",
                            "Get supported query fields"),

                    Map.entry(
                            "generateMetric",
                            "Generate dynamic metrics"),

                    Map.entry(
                            "getKpi",
                            "Calculate KPI"),

                    Map.entry(
                            "getSummary",
                            "Calculate summary metrics"),

                    Map.entry(
                            "getChartData",
                            "Generate chart data"),

                    Map.entry(
                            "exportDatasetCsv",
                            "Download dataset as CSV"),

                    Map.entry(
                            "exportDatasetExcel",
                            "Download dataset as Excel"),

                    Map.entry(
                            "exportDashboardCsv",
                            "Download dashboard metrics as CSV"),

                    Map.entry(
                            "exportDashboardExcel",
                            "Download dashboard metrics as Excel")
            );

    @Bean
    public OperationCustomizer dashboardOperationCustomizer() {

        return (operation, handlerMethod) -> {

            String controllerName =
                    handlerMethod.getBeanType()
                            .getSimpleName();

            String methodName =
                    handlerMethod.getMethod()
                            .getName();

            // Assign controller category

            String tag =
                    CONTROLLER_TAGS.get(controllerName);

            if (tag != null) {
                operation.setTags(List.of(tag));
            }

            // Add operation summary

            if (operation.getSummary() == null) {

                operation.setSummary(
                        SUMMARIES.getOrDefault(
                                methodName,
                                formatMethodName(methodName)
                        )
                );
            }

            // Public authentication endpoints

            boolean publicEndpoint =
                    "AuthController".equals(controllerName)
                            && (
                            "login".equals(methodName)
                                    || "register".equals(methodName)
                                    || "registerUser".equals(methodName)
                                    || "loginUser".equals(methodName)
                    );

            if (publicEndpoint) {

                operation.setSecurity(List.of());

            } else {

                operation.setSecurity(
                        List.of(
                                new SecurityRequirement()
                                        .addList(
                                                OpenApiConfig.SECURITY_SCHEME
                                        )
                        )
                );
            }

            // Standard API responses

            ApiResponses responses =
                    operation.getResponses();

            if (responses == null) {

                responses = new ApiResponses();

                operation.setResponses(responses);
            }

            responses.putIfAbsent(
                    "400",
                    new ApiResponse()
                            .description("Invalid request")
            );

            responses.putIfAbsent(
                    "401",
                    new ApiResponse()
                            .description("Authentication failed")
            );

            if (!publicEndpoint) {

                responses.putIfAbsent(
                        "403",
                        new ApiResponse()
                                .description("Access denied")
                );

                responses.putIfAbsent(
                        "404",
                        new ApiResponse()
                                .description("Resource not found")
                );
            }

            responses.putIfAbsent(
                    "409",
                    new ApiResponse()
                            .description("Database constraint violation")
            );

            responses.putIfAbsent(
                    "500",
                    new ApiResponse()
                            .description("Internal server error")
            );

            // Document downloadable files

            if ("ExportController".equals(controllerName)) {

                configureExportResponse(
                        operation,
                        methodName
                );
            }

            return operation;
        };
    }

    private void configureExportResponse(
            Operation operation,
            String methodName) {

        String mediaType;

        if (methodName.endsWith("Csv")) {

            mediaType = "text/csv";

        } else if (methodName.endsWith("Excel")) {

            mediaType =
                    "application/vnd.openxmlformats-"
                            + "officedocument.spreadsheetml.sheet";

        } else {

            return;
        }

        Schema<String> schema = new Schema<>();

        schema.setType("string");
        schema.setFormat("binary");

        Content content = new Content();

        content.addMediaType(
                mediaType,
                new MediaType().schema(schema)
        );

        operation.getResponses().addApiResponse(
                "200",
                new ApiResponse()
                        .description("File generated successfully")
                        .content(content)
        );
    }

    private String formatMethodName(String methodName) {

        if (methodName == null || methodName.isBlank()) {
            return "API operation";
        }

        String formatted = methodName.replaceAll(
                "([a-z])([A-Z])",
                "$1 $2"
        );

        return Character.toUpperCase(formatted.charAt(0))
                + formatted.substring(1);
    }
}