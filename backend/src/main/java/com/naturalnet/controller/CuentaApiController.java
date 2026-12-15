package com.naturalnet.controller;

import com.naturalnet.dto.CambioClaveRequest;
import com.naturalnet.dto.CuentaResponse;
import com.naturalnet.dto.ValidationProblemDetail;
import com.naturalnet.service.CuentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** La cuenta del token: sus datos (Tu perfil, Ajustes) y cambiar la clave. */
@RestController
@RequestMapping("/api/cuenta")
@Tag(name = "Cuenta")
@SecurityRequirement(name = "bearerAuth")
@ApiResponse(responseCode = "401", description = "Token ausente o inválido",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
public class CuentaApiController {

    private final CuentaService cuentaService;

    public CuentaApiController(CuentaService cuentaService) {
        this.cuentaService = cuentaService;
    }

    @GetMapping
    @Operation(summary = "Mis datos", description = "Nombre, correo, tipo de cuenta y fecha de alta. Nunca la clave.")
    @ApiResponse(responseCode = "200", description = "Datos de la cuenta", useReturnTypeSchema = true)
    public CuentaResponse datos(Authentication authentication) {
        // authentication.getName() es el "sub" del JWT: el correo.
        return cuentaService.datos(authentication.getName());
    }

    @PutMapping("/clave")
    @Operation(summary = "Cambiar mi clave", description = "Pide la clave actual. El token sigue sirviendo hasta que venza.")
    @ApiResponse(responseCode = "204", description = "Clave cambiada", content = @Content)
    @ApiResponse(responseCode = "400", description = "Clave actual incorrecta o claves nuevas distintas",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ValidationProblemDetail.class)))
    public ResponseEntity<Void> cambiarClave(Authentication authentication, @Valid @RequestBody CambioClaveRequest request) {
        cuentaService.cambiarClave(authentication.getName(), request.getActual(), request.getNueva(), request.getRepetir());
        return ResponseEntity.noContent().build();
    }
}
