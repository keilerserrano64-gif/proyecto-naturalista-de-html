package com.naturalnet.controller;

import com.naturalnet.dto.ContactoRequest;
import com.naturalnet.dto.MensajeResponse;
import com.naturalnet.dto.ValidationProblemDetail;
import com.naturalnet.service.MensajeContactoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Formulario de Soporte: cualquiera (con cuenta o invitado) puede mandar un mensaje. */
@RestController
@RequestMapping("/api/contacto")
@Tag(name = "Soporte")
public class ContactoApiController {

    private final MensajeContactoService service;

    public ContactoApiController(MensajeContactoService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Enviar un mensaje de soporte", description = "Público. Lo revisa el personal en Admin → Mensajes.")
    @ApiResponse(responseCode = "201", description = "Mensaje guardado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Campos inválidos",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ValidationProblemDetail.class)))
    public ResponseEntity<MensajeResponse> enviar(@Valid @RequestBody ContactoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.guardar(request));
    }
}
