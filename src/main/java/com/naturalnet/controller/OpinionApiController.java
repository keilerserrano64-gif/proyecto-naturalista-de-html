package com.naturalnet.controller;

import com.naturalnet.service.OpinionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Promedio y cantidad de opiniones en JSON, para que opiniones.js los muestre sin recargar. */
@RestController
public class OpinionApiController {

    private final OpinionService service;

    public OpinionApiController(OpinionService service) {
        this.service = service;
    }

    /** Ejemplo de respuesta: {"promedio": 4.3, "cantidad": 12} */
    @GetMapping("/api/opiniones/resumen")
    public ResumenOpiniones resumen() {
        return new ResumenOpiniones(service.promedio(), service.cantidad());
    }

    public record ResumenOpiniones(double promedio, long cantidad) {
    }
}
