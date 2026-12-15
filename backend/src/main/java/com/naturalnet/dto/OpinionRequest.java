package com.naturalnet.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** DTO de entrada: el formulario "Danos tu opinión" de Tu perfil. La fecha la pone el servidor. */
public class OpinionRequest {

    // @NotNull y no @NotBlank: un nombre vacío ya lo rechaza @Size (así sale un solo mensaje).
    @NotNull(message = "Escribe tu nombre.")
    @Size(min = 2, max = 60, message = "El nombre debe tener entre 2 y 60 caracteres.")
    private String nombre;

    // Integer y no int: así un formulario sin estrellas llega como null y se avisa con @NotNull.
    @NotNull(message = "Elige de 1 a 5 estrellas.")
    @Min(value = 1, message = "Elige de 1 a 5 estrellas.")
    @Max(value = 5, message = "Elige de 1 a 5 estrellas.")
    private Integer estrellas;

    @NotNull(message = "Escribe tu comentario.")
    @Size(min = 5, max = 300, message = "El comentario debe tener entre 5 y 300 caracteres.")
    private String comentario;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre == null ? null : nombre.strip();
    }

    public Integer getEstrellas() {
        return estrellas;
    }

    public void setEstrellas(Integer estrellas) {
        this.estrellas = estrellas;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario == null ? null : comentario.strip();
    }
}
