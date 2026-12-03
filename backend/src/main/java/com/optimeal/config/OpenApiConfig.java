package com.optimeal.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Swagger UI arayüzünde JWT Bearer token ile kimlik doğrulama yapılabilmesini sağlayan OpenAPI yapılandırma sınıfıdır.
@Configuration
public class OpenApiConfig {

    // Swagger UI üzerinde JWT Bearer kimlik doğrulama şemasını tanımlayan ve tüm isteklere güvenlik gereksinimini ekleyen OpenAPI yapılandırma bileşenidir.
    @Bean
    public OpenAPI customOpenAPI() {
        final String securitySchemeName = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("OptiMeal API")
                        .version("v1.0")
                        .description("OptiMeal - Kişiselleştirilmiş Kalori, Makro ve Mikro Besin Takip Sistemi REST API Dokümantasyonu"))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
