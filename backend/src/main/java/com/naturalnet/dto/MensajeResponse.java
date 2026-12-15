package com.naturalnet.dto;

import com.naturalnet.entity.MensajeContacto;

import java.time.LocalDateTime;

/** DTO de salida: un mensaje de soporte para el personal. */
public record MensajeResponse(Long id, String nombre, String correo, String mensaje, LocalDateTime fecha, boolean leido) {

    public static MensajeResponse desde(MensajeContacto m) {
        return new MensajeResponse(m.getId(), m.getNombre(), m.getCorreo(), m.getMensaje(), m.getFecha(), m.isLeido());
    }
}
