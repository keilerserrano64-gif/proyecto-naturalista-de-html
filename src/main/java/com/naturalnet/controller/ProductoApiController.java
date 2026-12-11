package com.naturalnet.controller;

import com.naturalnet.service.ProductoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Productos en JSON para la búsqueda en vivo, con los mismos filtros que /productos.
 * Ejemplo: /api/productos?buscar=te&categoria=tes
 */
@RestController
public class ProductoApiController {

    private final ProductoService productoService;

    public ProductoApiController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping("/api/productos")
    public List<ProductoDto> buscar(@RequestParam(required = false) String buscar,
                                    @RequestParam(required = false) String categoria) {
        return productoService.listar(buscar, categoria).stream()
                .map(ProductoDto::desde)
                .toList();
    }
}
