package com.naturalnet.controller;

import com.naturalnet.model.Producto;

/**
 * Un producto en JSON para la búsqueda en vivo (productos.js).
 * Se usa en lugar de la entidad para mandar solo los datos que la página necesita.
 *
 * @param categoria la clave de la categoría ("tes")
 */
public record ProductoDto(Long id, String nombre, String descripcion, String imagen, String categoria) {

    public static ProductoDto desde(Producto producto) {
        return new ProductoDto(
                producto.getId(),
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getImagen(),
                producto.getCategoria().getClave());
    }
}
