package com.naturalnet.controller;

import com.naturalnet.dto.OpinionRequest;
import com.naturalnet.dto.OpinionResponse;
import com.naturalnet.dto.ResumenOpinionesResponse;
import com.naturalnet.dto.ValidationProblemDetail;
import com.naturalnet.service.OpinionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Opiniones: verlas es público, publicar pide cuenta y borrar es solo del personal. */
@RestController
@RequestMapping("/api/opiniones")
@Tag(name = "Opiniones", description = "Opiniones con estrellas de los usuarios")
public class OpinionApiController {

    private final OpinionService service;

    public OpinionApiController(OpinionService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar opiniones", description = "La más nueva primero.")
    @ApiResponse(responseCode = "200", description = "Lista de opiniones", useReturnTypeSchema = true)
    public List<OpinionResponse> listar() {
        return service.listar();
    }

    @GetMapping("/resumen")
    @Operation(summary = "Resumen de opiniones", description = "Promedio de estrellas (con un decimal) y cantidad.")
    @ApiResponse(responseCode = "200", description = "Resumen", useReturnTypeSchema = true)
    public ResumenOpinionesResponse resumen() {
        return new ResumenOpinionesResponse(service.promedio(), service.cantidad());
    }

    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Publicar una opinión", description = "Requiere token (cliente o personal).")
    @ApiResponse(responseCode = "201", description = "Opinión publicada", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Campos inválidos",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ValidationProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<OpinionResponse> publicar(@Valid @RequestBody OpinionRequest request) {
        OpinionResponse creada = service.guardar(request);
        return ResponseEntity.created(URI.create("/api/opiniones")).body(creada);
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Borrar una opinión", description = "Solo el personal (ADMIN).")
    @ApiResponse(responseCode = "204", description = "Opinión borrada", content = @Content)
    @ApiResponse(responseCode = "404", description = "La opinión no existe",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> borrar(@PathVariable("id") Long id) {
        service.borrar(id);
        return ResponseEntity.noContent().build();
    }
}
