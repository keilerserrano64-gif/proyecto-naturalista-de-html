package com.naturalnet.dto;

import java.time.LocalDate;

/**
 * DTO de salida: los datos de la cuenta que inició sesión (Tu perfil y Ajustes). Nunca lleva la clave.
 *
 * @param tipo ADMIN (personal) o CLIENTE
 * @param foto foto de perfil como data URL, o null si no tiene (la página muestra la silueta gris)
 */
public record CuentaResponse(String nombre, String correo, String tipo, LocalDate desde, String foto) { }
