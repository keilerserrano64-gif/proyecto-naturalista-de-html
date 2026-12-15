package com.naturalnet.entity;

/**
 * Cómo paga el cliente. La página no cobra ni pide datos de tarjetas:
 * solo guarda cómo se va a pagar al entregar el pedido.
 */
public enum MetodoPago {
    CONTRA_ENTREGA("Efectivo contra entrega"),
    TRANSFERENCIA("Transferencia (Nequi o banco)");

    private final String texto;

    MetodoPago(String texto) {
        this.texto = texto;
    }

    public String getTexto() {
        return texto;
    }
}
