package com.finova.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_AUTH = "BearerAuthentication";

    @Bean
    public OpenAPI finovaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Finova Digital Banking & Loan Management API")
                        .version("1.0.0")
                        .description("Simulated digital banking, double-entry ledger, KYC, loan origination, credit risk, and EMI management REST APIs.")
                        .contact(new Contact().name("Finova Engineering").email("support@finova.local")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                                .name(BEARER_AUTH)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
