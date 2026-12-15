package com.naturalnet.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

// Esquema "bearerAuth": el botón Authorize de Swagger UI pide el JWT de POST /api/auth/login.
/**
 * Datos que muestra la documentación de la API en Swagger UI (/swagger-ui.html).
 * La dependencia springdoc ya genera la documentación; esta clase solo pone título y descripción.
 */
@io.swagger.v3.oas.annotations.security.SecurityScheme(name = "bearerAuth",
        type = io.swagger.v3.oas.annotations.enums.SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Naturalnet API",
        version = "1.0",
        description = "Tienda naturista: catálogo público, cuenta con JWT, compras (CLIENTE) y administración (ADMIN)."
))
public class OpenApiConfig {
}
