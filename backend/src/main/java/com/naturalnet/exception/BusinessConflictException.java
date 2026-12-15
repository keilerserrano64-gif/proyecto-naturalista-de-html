package com.naturalnet.exception;

// Distingue un conflicto con el estado de los datos (por ejemplo, un producto agotado) de un recurso inexistente.
public class BusinessConflictException extends RuntimeException {
    public BusinessConflictException(String message) {
        super(message);
    }
}
