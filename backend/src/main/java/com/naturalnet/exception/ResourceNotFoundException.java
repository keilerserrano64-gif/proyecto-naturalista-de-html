package com.naturalnet.exception;

/**
 * Se lanza cuando se pide algo que no existe (un producto, una categoría...).
 * Es una excepción de Java: no lleva @Component ni conoce códigos HTTP.
 * GlobalExceptionHandler la convierte en un 404 para la API.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
