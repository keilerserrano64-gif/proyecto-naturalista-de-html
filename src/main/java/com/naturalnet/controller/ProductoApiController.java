package com.naturalnet.controller;

import com.naturalnet.dto.ProductoResponse;
import com.naturalnet.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Productos en JSON. La búsqueda en vivo de la página (productos.js) usa GET /api/productos.
 * Ejemplo: /api/productos?buscar=te&categoria=tes
 */
@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Consulta del catálogo de Naturalnet")
public class ProductoApiController {

    private final ProductoService productoService;

    public ProductoApiController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    @Operation(summary = "Listar o buscar productos",
            description = "Sin parámetros devuelve todos. La búsqueda no distingue tildes ni mayúsculas. "
                    + "Si no hay coincidencias responde 200 con una lista vacía, no 404.")
    @ApiResponse(responseCode = "200", description = "Lista de productos", useReturnTypeSchema = true)
    public List<ProductoResponse> buscar(
            @Parameter(description = "Texto a buscar en el nombre (o en la descripción)", example = "te")
            @RequestParam(required = false) String buscar,
            @Parameter(description = "Clave de la categoría: vitaminas, tes o mieles", example = "tes")
            @RequestParam(required = false) String categoria) {
        return productoService.buscar(buscar, categoria);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un producto", description = "Busca el producto por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "El id no es un número entero",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "El producto no existe",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ProductoResponse obtener(
            @Parameter(description = "Identificador del producto", example = "1")
            @PathVariable Long id) {
        return productoService.obtener(id);
    }
}
