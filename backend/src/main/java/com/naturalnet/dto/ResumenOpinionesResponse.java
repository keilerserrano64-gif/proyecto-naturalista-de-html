package com.naturalnet.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** DTO de salida: promedio y cantidad de opiniones. Ejemplo: {"promedio": 4.3, "cantidad": 12} */
@Schema(description = "Resumen de las opiniones de la tienda")
public record ResumenOpinionesResponse(
        @Schema(description = "Promedio de estrellas con un decimal (0 si no hay opiniones)", example = "4.3") double promedio,
        @Schema(description = "Cuántas opiniones hay", example = "12") long cantidad) {
}
