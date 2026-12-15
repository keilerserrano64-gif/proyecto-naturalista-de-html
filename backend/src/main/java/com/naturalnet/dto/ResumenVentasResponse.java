package com.naturalnet.dto;

/**
 * DTO de salida: los números de la tarjeta "Ventas" del panel de administración.
 *
 * @param totalVendido pesos de las ventas que no se cancelaron
 */
public record ResumenVentasResponse(long cantidad, long pendientes, long totalVendido) {
}
