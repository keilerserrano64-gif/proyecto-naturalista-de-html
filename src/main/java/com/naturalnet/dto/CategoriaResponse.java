package com.naturalnet.dto;

import com.naturalnet.entity.Categoria;
import io.swagger.v3.oas.annotations.media.Schema;

/** DTO de salida: los datos públicos de una categoría, sin la entidad JPA. */
@Schema(description = "Categoría de la tienda")
public record CategoriaResponse(
        @Schema(description = "Identificador", example = "2") Long id,
        @Schema(description = "Clave que se usa en los filtros", example = "tes") String clave,
        @Schema(description = "Nombre que se ve en la página", example = "Tés Naturales") String nombre) {

    public static CategoriaResponse desde(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getClave(), categoria.getNombre());
    }
}
