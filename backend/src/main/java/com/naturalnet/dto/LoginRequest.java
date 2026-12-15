package com.naturalnet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

// DTO de entrada. Nunca registrar su contenido ni incluirlo en el JWT.
public record LoginRequest(
        @NotBlank @Size(max = 120) @Schema(description = "Correo de la cuenta", example = "cliente@correo.com") String username,
        @NotBlank @Size(max = 72) @Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY) String password) { }
