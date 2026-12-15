package com.naturalnet.dto;

import com.naturalnet.entity.EstadoVenta;
import jakarta.validation.constraints.NotNull;

/** DTO de entrada: el nuevo estado de un pedido (PENDIENTE, ENVIADA, ENTREGADA o CANCELADA). */
public record EstadoVentaRequest(@NotNull(message = "Elige un estado.") EstadoVenta estado) { }
