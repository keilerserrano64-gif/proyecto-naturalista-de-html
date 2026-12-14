package com.naturalnet.dto;

import com.naturalnet.entity.Producto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada: lo que llega del formulario de administración para crear o editar un producto.
 * No es una tabla y no trae id: el id va en la dirección (/admin/productos/{id}) y lo pone MySQL.
 * La categoría llega solo como su id; el servicio busca la categoría real.
 */
public class ProductoRequest {

    @NotBlank(message = "Escribe el nombre del producto.")
    @Size(max = 100, message = "El nombre debe tener como máximo 100 caracteres.")
    private String nombre;

    @NotBlank(message = "Escribe la descripción del producto.")
    @Size(max = 500, message = "La descripción debe tener como máximo 500 caracteres.")
    private String descripcion;

    /** Nombre del archivo en static/img/productos, por ejemplo 12.png */
    @NotBlank(message = "Escribe el nombre de la imagen.")
    @Size(max = 100, message = "El nombre de la imagen debe tener como máximo 100 caracteres.")
    private String imagen;

    @NotNull(message = "Elige una categoría.")
    @Positive(message = "Elige una categoría.")
    private Long categoriaId;

    public ProductoRequest() {
    }

    /** Llena el formulario de "Editar producto" con los datos que ya tiene. */
    public static ProductoRequest desde(Producto producto) {
        ProductoRequest request = new ProductoRequest();
        request.setNombre(producto.getNombre());
        request.setDescripcion(producto.getDescripcion());
        request.setImagen(producto.getImagen());
        request.setCategoriaId(producto.getCategoria().getId());
        return request;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
    }
}
