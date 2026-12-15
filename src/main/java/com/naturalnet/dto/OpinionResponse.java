package com.naturalnet.dto;

import com.naturalnet.entity.Opinion;

import java.time.LocalDate;

/** DTO de salida: una opinión publicada. */
public record OpinionResponse(Long id, String nombre, int estrellas, String comentario, LocalDate fecha) {

    public static OpinionResponse desde(Opinion opinion) {
        return new OpinionResponse(opinion.getId(), opinion.getNombre(), opinion.getEstrellas(),
                opinion.getComentario(), opinion.getFecha());
    }
}
