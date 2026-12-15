package com.naturalnet.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** DTO de entrada: el formulario de Soporte. La fecha y "leído" los pone el servidor. */
public class ContactoRequest {

    @NotBlank(message = "Escribe tu nombre.")
    @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres.")
    private String nombre;

    @NotBlank(message = "Escribe tu correo.")
    @Email(regexp = "[^\\s@]+@[^\\s@]+\\.[^\\s@]+", message = "Escribe un correo válido.")
    @Size(max = 120, message = "El correo debe tener como máximo 120 caracteres.")
    private String correo;

    @NotBlank(message = "Escribe tu mensaje.")
    @Size(min = 10, max = 500, message = "El mensaje debe tener entre 10 y 500 caracteres.")
    private String mensaje;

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

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje == null ? null : mensaje.strip();
    }
}
