package com.shopflow.backend.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Swagger UI : /swagger-ui . Le bouton "Authorize" accepte l'access token (Bearer). */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "ShopFlow API",
        version = "1.0",
        description = "API REST de la boutique de chaussures ShopFlow"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
