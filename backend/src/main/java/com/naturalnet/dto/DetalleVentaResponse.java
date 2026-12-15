package com.naturalnet.dto;

import com.naturalnet.entity.DetalleVenta;

/** DTO de salida: un producto de un pedido, con el precio que se pagó. */
public record DetalleVentaResponse(String nombre, String imagen, int precioUnitario, int cantidad, int subtotal) {

    public static DetalleVentaResponse desde(DetalleVenta detalle) {
        return new DetalleVentaResponse(detalle.getNombre(), detalle.getImagen(),
                detalle.getPrecioUnitario(), detalle.getCantidad(), detalle.getSubtotal());
    }
}
