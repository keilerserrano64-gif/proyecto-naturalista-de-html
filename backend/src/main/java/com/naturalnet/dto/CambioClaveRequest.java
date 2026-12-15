package com.naturalnet.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formulario de Ajustes para cambiar la clave. */
public class CambioClaveRequest {

    @NotNull(message = "Escribe tu clave actual.")
    @Size(min = 1, message = "Escribe tu clave actual.")
    private String actual;

    @NotNull(message = "Escribe la clave nueva.")
    @Size(min = 8, max = 72, message = "La clave debe tener entre 8 y 72 caracteres.")
    private String nueva;

    @NotNull(message = "Repite la clave nueva.")
    private String repetir;

    public String getActual() {
        return actual;
    }

    public void setActual(String actual) {
        this.actual = actual;
    }

    public String getNueva() {
        return nueva;
    }

    public void setNueva(String nueva) {
        this.nueva = nueva;
    }

    public String getRepetir() {
        return repetir;
    }

    public void setRepetir(String repetir) {
        this.repetir = repetir;
    }
}
