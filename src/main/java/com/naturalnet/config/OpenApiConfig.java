package com.naturalnet.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

/**
 * Datos que muestra la documentación de la API en Swagger UI (/swagger-ui.html).
 * La dependencia springdoc ya genera la documentación; esta clase solo pone título y descripción.
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Naturalnet API",
        version = "1.0",
        description = "Catálogo de la tienda naturista: productos, categorías y resumen de opiniones."
))
public class OpenApiConfig {
}
