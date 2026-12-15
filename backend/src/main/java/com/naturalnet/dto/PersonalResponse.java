package com.naturalnet.dto;

import com.naturalnet.entity.Personal;

import java.time.LocalDate;

/** DTO de salida: un administrador (sin su clave). */
public record PersonalResponse(Long id, String nombre, String correo, LocalDate fechaAlta) {

    public static PersonalResponse desde(Personal p) {
        return new PersonalResponse(p.getId(), p.getNombre(), p.getCorreo(), p.getFechaAlta());
    }
}
