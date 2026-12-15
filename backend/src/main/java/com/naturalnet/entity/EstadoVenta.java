package com.naturalnet.entity;

/**
 * En qué va un pedido. Se guarda en MySQL como texto (PENDIENTE, ENVIADA...).
 * CANCELADA es final: al cancelar, las unidades vuelven a la bodega.
 */
public enum EstadoVenta {
    PENDIENTE("Pendiente"),
    ENVIADA("Enviada"),
    ENTREGADA("Entregada"),
    CANCELADA("Cancelada");

    private final String texto;

    EstadoVenta(String texto) {
        this.texto = texto;
    }

    /** Cómo se muestra en la página: "Pendiente". */
    public String getTexto() {
        return texto;
    }
}
