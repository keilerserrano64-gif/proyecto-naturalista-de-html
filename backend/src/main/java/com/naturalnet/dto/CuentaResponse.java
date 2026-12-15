package com.naturalnet.dto;

import java.time.LocalDate;

/**
 * DTO de salida: los datos de la cuenta que inició sesión (Tu perfil y Ajustes). Nunca lleva la clave.
 *
 * @param tipo ADMIN (personal) o CLIENTE
 */
public record CuentaResponse(String nombre, String correo, String tipo, LocalDate desde) { }
