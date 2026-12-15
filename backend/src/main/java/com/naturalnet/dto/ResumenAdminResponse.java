package com.naturalnet.dto;

/** DTO de salida: los números de las tarjetas del panel de administración. */
public record ResumenAdminResponse(long productos, long categorias, long mensajes, long mensajesNuevos,
                                   long opiniones, double promedio, long personal, long clientes,
                                   ResumenVentasResponse ventas) { }
