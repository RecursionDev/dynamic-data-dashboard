package com.recursiondev.dashboard.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME =
            "bearerAuth";

    @Bean
    public OpenAPI dashboardOpenAPI() {

        return new OpenAPI()

                .info(new Info()

                        .title(
                                "Dynamic Data Dashboard Builder API"
                        )

                        .description(
                                "Enterprise Dashboard as a Service "
                                        + "platform for Axlero. Supports JWT "
                                        + "authentication, workspace management, "
                                        + "dynamic aggregation, widget management, "
                                        + "caching and CSV/Excel exports."
                        )

                        .version("1.0.0")

                        .contact(new Contact()
                                .name("RecursionDev Team"))
                )

                .addSecurityItem(
                        new SecurityRequirement()
                                .addList(SECURITY_SCHEME)
                )

                .components(
                        new Components()
                                .addSecuritySchemes(
                                        SECURITY_SCHEME,
                                        new SecurityScheme()
                                                .name(SECURITY_SCHEME)
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT")
                                )
                );
    }
}