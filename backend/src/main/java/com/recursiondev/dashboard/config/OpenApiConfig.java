package com.recursiondev.dashboard.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.servers.Server;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    public static final String SECURITY_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI dashboardOpenAPI() {

        return new OpenAPI()

                .info(new Info()
                        .title("Dynamic Data Dashboard Builder API")
                        .version("1.0.0")
                        .description(
                                "Axlero Enterprise Dashboard Platform. "
                                        + "Provides authentication, workspace "
                                        + "management, dynamic queries, widgets, "
                                        + "metrics and CSV/Excel exports."
                        )
                        .contact(new Contact()
                                .name("RecursionDev Team"))
                )

                .servers(List.of(
                        new Server()
                                .url("/")
                                .description("Application Server")
                ))

                .addSecurityItem(
                        new SecurityRequirement()
                                .addList(SECURITY_SCHEME)
                )

                .components(
                        new Components()
                                .addSecuritySchemes(
                                        SECURITY_SCHEME,
                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT")
                                                .description(
                                                        "Enter your JWT token"
                                                )
                                )
                );
    }
}