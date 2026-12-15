package com.naturalnet.exception;

/**
 * Un dato del formulario que @Valid no puede revisar solo: correo ya usado, claves que no coinciden,
 * clave actual incorrecta... GlobalExceptionHandler la convierte en un 400 con el mismo formato
 * que los errores de @Valid (ValidationProblemDetail), así la página la muestra debajo del campo.
 */
public class CampoInvalidoException extends RuntimeException {

    private final String campo;

    public CampoInvalidoException(String campo, String message) {
        super(message);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
