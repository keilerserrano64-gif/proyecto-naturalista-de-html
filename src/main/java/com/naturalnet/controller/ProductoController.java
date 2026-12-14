package com.naturalnet.controller;

import com.naturalnet.entity.Producto;
import com.naturalnet.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Catálogo con buscador y filtro por categoría.
 * Ejemplo: /productos?buscar=miel&categoria=mieles
 */
@Controller
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping("/productos")
    public String catalogo(@RequestParam(required = false) String buscar,
                           @RequestParam(required = false) String categoria,
                           Model model) {
        String texto = buscar == null ? "" : buscar.trim();
        String clave = productoService.existeCategoria(categoria) ? categoria : "";

        List<Producto> productos = productoService.listar(texto, clave);

        model.addAttribute("productos", productos);
        model.addAttribute("grupos", productoService.agrupar(productos));
        model.addAttribute("categorias", productoService.categorias());
        model.addAttribute("buscar", texto);
        model.addAttribute("categoria", clave);
        model.addAttribute("hayFiltro", !texto.isEmpty() || !clave.isEmpty());
        model.addAttribute("resumen", productoService.resumen(productos.size(), texto, clave));
        return "productos";
    }
}
