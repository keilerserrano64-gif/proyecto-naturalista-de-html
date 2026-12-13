package com.naturalnet.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos del formulario para crear una cuenta: "Crear cuenta" (cliente),
 * "Primer administrador" y "Agregar personal". No es una tabla: la clave
 * llega tal cual y el servicio la guarda cifrada.
 */
public class CuentaForm {

    @NotNull(message = "Escribe tu nombre.")
    @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres.")
    private String nombre;

    @NotNull(message = "Escribe tu correo.")
    @Size(min = 1, max = 120, message = "Escribe un correo de máximo 120 caracteres.")
    @Email(regexp = "[^\\s@]+@[^\\s@]+\\.[^\\s@]+", message = "Escribe un correo válido.")
    private String correo;

    // BCrypt solo usa los primeros 72 bytes de la clave.
    @NotNull(message = "Escribe una clave.")
    @Size(min = 8, max = 72, message = "La clave debe tener entre 8 y 72 caracteres.")
    private String clave;

    @NotNull(message = "Repite la clave.")
    private String repetir;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre == null ? null : nombre.strip();
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo == null ? null : correo.strip();
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public String getRepetir() {
        return repetir;
    }

    public void setRepetir(String repetir) {
        this.repetir = repetir;
    }
}
