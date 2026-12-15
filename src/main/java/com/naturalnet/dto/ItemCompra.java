package com.naturalnet.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Un producto del carrito al pagar: cuál y cuántas unidades (máximo 20 por producto). */
public record ItemCompra(
        @NotNull(message = "Falta el producto.") @Positive(message = "Producto inválido.") Long productoId,
        @NotNull(message = "Falta la cantidad.") @Min(value = 1, message = "La cantidad mínima es 1.")
        @Max(value = 20, message = "Se pueden pedir máximo 20 unidades de cada producto.") Integer cantidad) { }
