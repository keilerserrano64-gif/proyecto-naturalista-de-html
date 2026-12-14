package com.naturalnet.dto;

import com.naturalnet.entity.Categoria;
import com.naturalnet.entity.Producto;

import java.util.List;

/**
 * Los productos de una categoría, para mostrarlos juntos en una fila de la página
 * (por ejemplo "Tés Naturales (20)"). No es una tabla de la base de datos.
 */
public class GrupoProductos {

    private final Categoria categoria;
    private final List<Producto> productos;

    public GrupoProductos(Categoria categoria, List<Producto> productos) {
        this.categoria = categoria;
        this.productos = List.copyOf(productos);
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public List<Producto> getProductos() {
        return productos;
    }

    public int getCantidad() {
        return productos.size();
    }
}
