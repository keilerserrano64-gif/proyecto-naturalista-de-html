package com.naturalnet.dto;

import com.naturalnet.entity.MetodoPago;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * DTO de entrada: el formulario de "Finalizar compra" con los productos del carrito.
 * El carrito vive en el navegador (localStorage); al pagar se mandan sus productos aquí.
 * Los precios NO llegan del navegador: el servidor usa los de la base de datos.
 */
public class CompraRequest {

    @NotBlank(message = "Escribe la dirección de entrega.")
    @Size(max = 150, message = "La dirección debe tener como máximo 150 caracteres.")
    private String direccion;

    @NotBlank(message = "Escribe un teléfono de contacto.")
    @Pattern(regexp = "\\+?[0-9 ]{7,20}", message = "Escribe un teléfono válido, solo números: por ejemplo 3001234567.")
    private String telefono;

    @NotNull(message = "Elige cómo vas a pagar.")
    private MetodoPago metodoPago;

    @NotEmpty(message = "Tu carrito está vacío.")
    @Size(max = 60, message = "El carrito tiene demasiados productos.")
    private List<@Valid ItemCompra> productos;

    public List<ItemCompra> getProductos() {
        return productos;
    }

    public void setProductos(List<ItemCompra> productos) {
        this.productos = productos;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public MetodoPago getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(MetodoPago metodoPago) {
        this.metodoPago = metodoPago;
    }
}
