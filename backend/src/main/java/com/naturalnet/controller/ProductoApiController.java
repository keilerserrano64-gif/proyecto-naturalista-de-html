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
import com.naturalnet.dto.ProductoRequest;
import com.naturalnet.dto.ValidationProblemDetail;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

import java.util.List;

/**
 * Productos en JSON. La búsqueda en vivo de la página (productos.js) usa GET /api/productos.
 * Ejemplo: /api/productos?buscar=te&categoria=tes
 */
@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Consulta y CRUD del catálogo de Naturalnet")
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

    @GetMapping("/{id}/relacionados")
    @Operation(summary = "Productos relacionados", description = "Hasta 4 productos de la misma categoría.")
    @ApiResponse(responseCode = "200", description = "Lista, posiblemente vacía", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "El producto no existe",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public List<ProductoResponse> relacionados(@PathVariable("id") Long id) {
        return productoService.relacionados(id, 4);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @Operation(summary = "Crear un producto", description = "Solo ADMIN. MySQL asigna el id.")
    @ApiResponses({
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "403", description = "Se requiere rol ADMIN", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "201", description = "Producto creado", useReturnTypeSchema = true,
                headers = @Header(name = "Location", description = "Ruta para consultar el producto creado",
                        schema = @Schema(type = "string", example = "/api/productos/61"))),
        @ApiResponse(responseCode = "400", description = "JSON inválido o campos que incumplen la validación",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ValidationProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "La categoría indicada no existe",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoRequest request) {
        ProductoResponse creado = productoService.crear(request);
        // 201 Created y Location indican dónde consultar el recurso recién creado.
        return ResponseEntity.created(URI.create("/api/productos/" + creado.id())).body(creado);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un producto", description = "Solo ADMIN. Sustituye todos los campos; no crea si el id no existe.")
    @ApiResponses({
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "403", description = "Se requiere rol ADMIN", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "200", description = "Producto actualizado", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Campos inválidos",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ValidationProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "El producto o la categoría no existen",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ProductoResponse actualizar(@PathVariable("id") Long id, @Valid @RequestBody ProductoRequest request) {
        return productoService.actualizar(id, request);
    }

    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un producto", description = "Solo ADMIN. Los pedidos viejos conservan nombre y precio.")
    @ApiResponses({
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "403", description = "Se requiere rol ADMIN", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "204", description = "Producto eliminado", content = @Content),
        @ApiResponse(responseCode = "404", description = "El producto no existe",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> borrar(@PathVariable("id") Long id) {
        productoService.borrar(id);
        return ResponseEntity.noContent().build(); // 204 no lleva JSON.
    }
}
