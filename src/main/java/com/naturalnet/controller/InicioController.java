package com.naturalnet.controller;

import com.naturalnet.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Página de inicio, con algunos productos destacados de cada categoría. */
@Controller
public class InicioController {

    private static final int DESTACADOS_POR_CATEGORIA = 3;

    private final ProductoService productoService;

    public InicioController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("destacados", productoService.destacados(DESTACADOS_POR_CATEGORIA));
        return "index";
    }
}
