package com.naturalnet.dto;

import com.naturalnet.entity.EstadoVenta;
import com.naturalnet.entity.MetodoPago;
import com.naturalnet.entity.Venta;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO de salida: un pedido para "Mis compras" y para la lista de ventas del personal.
 * Se arma dentro de la transacción, así el JSON nunca toca la entidad.
 */
public record VentaResponse(Long id, LocalDateTime fecha, String cliente, String correo,
                            EstadoVenta estado, MetodoPago metodoPago, String direccion, String telefono,
                            int total, List<DetalleVentaResponse> detalles) {

    public static VentaResponse desde(Venta venta) {
        return new VentaResponse(
                venta.getId(),
                venta.getFecha(),
                venta.getCliente().getNombre(),
                venta.getCliente().getCorreo(),
                venta.getEstado(),
                venta.getMetodoPago(),
                venta.getDireccion(),
                venta.getTelefono(),
                venta.getTotal(),
                venta.getDetalles().stream().map(DetalleVentaResponse::desde).toList());
    }

    public int unidades() {
        return detalles.stream().mapToInt(DetalleVentaResponse::cantidad).sum();
    }

    /** El cliente solo puede cancelar mientras el pedido no ha salido. */
    public boolean isCancelable() {
        return estado == EstadoVenta.PENDIENTE;
    }
}
