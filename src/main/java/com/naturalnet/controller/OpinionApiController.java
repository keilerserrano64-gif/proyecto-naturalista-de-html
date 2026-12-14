package com.naturalnet.controller;

import com.naturalnet.dto.ResumenOpinionesResponse;
import com.naturalnet.service.OpinionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Promedio y cantidad de opiniones en JSON, para que opiniones.js los muestre sin recargar. */
@RestController
@RequestMapping("/api/opiniones")
@Tag(name = "Opiniones", description = "Resumen de las opiniones de los clientes")
public class OpinionApiController {

    private final OpinionService service;

    public OpinionApiController(OpinionService service) {
        this.service = service;
    }

    @GetMapping("/resumen")
    @Operation(summary = "Resumen de opiniones", description = "Promedio de estrellas (con un decimal) y cantidad.")
    @ApiResponse(responseCode = "200", description = "Resumen", useReturnTypeSchema = true)
    public ResumenOpinionesResponse resumen() {
        return new ResumenOpinionesResponse(service.promedio(), service.cantidad());
    }
}
