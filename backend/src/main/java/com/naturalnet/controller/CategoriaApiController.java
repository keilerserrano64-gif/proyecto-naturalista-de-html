package com.naturalnet.controller;

import com.naturalnet.dto.CategoriaResponse;
import com.naturalnet.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Las categorías en JSON (sus claves sirven para filtrar GET /api/productos?categoria=...). */
@RestController
@RequestMapping("/api/categorias")
@Tag(name = "Categorías", description = "Categorías de la tienda")
public class CategoriaApiController {

    private final ProductoService productoService;

    public CategoriaApiController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    @Operation(summary = "Listar categorías", description = "Devuelve las categorías ordenadas por id.")
    @ApiResponse(responseCode = "200", description = "Lista de categorías", useReturnTypeSchema = true)
    public List<CategoriaResponse> listar() {
        return productoService.categoriasResponse();
    }
}
