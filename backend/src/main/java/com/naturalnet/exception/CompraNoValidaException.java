package com.naturalnet.exception;

/**
 * La compra no se puede hacer: carrito vacío, un producto agotado o que ya no existe...
 * El mensaje se le muestra tal cual al cliente ("Solo quedan 2 unidades de Té Verde.").
 * Es un conflicto con los datos actuales: la API responde 409.
 */
public class CompraNoValidaException extends BusinessConflictException {

    public CompraNoValidaException(String message) {
        super(message);
    }
}
