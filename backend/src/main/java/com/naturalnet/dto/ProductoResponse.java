package com.naturalnet.dto;

import com.naturalnet.entity.Producto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO de salida: un producto en JSON (búsqueda en vivo de productos.js y la API).
 * Se usa en lugar de la entidad para mandar solo los datos que hacen falta.
 */
@Schema(description = "Producto publicado por la API, con su categoría")
public record ProductoResponse(
        @Schema(description = "Identificador generado por MySQL", example = "21") Long id,
        @Schema(description = "Nombre del producto", example = "Té Verde") String nombre,
        @Schema(description = "Descripción corta") String descripcion,
        @Schema(description = "Archivo de la imagen en /img/productos", example = "21.png") String imagen,
        @Schema(description = "Clave de la categoría", example = "tes") String categoria,
        @Schema(description = "Precio en pesos colombianos", example = "12000") int precio,
        @Schema(description = "Unidades disponibles; 0 = agotado", example = "25") int existencias) {

    public static ProductoResponse desde(Producto producto) {
        return new ProductoResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getImagen(),
                producto.getCategoria().getClave(),
                producto.getPrecio(),
                producto.getExistencias());
    }
}
