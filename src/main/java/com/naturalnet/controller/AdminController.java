package com.naturalnet.controller;

import com.naturalnet.model.MensajeContacto;
import com.naturalnet.service.MensajeContactoService;
import com.naturalnet.service.OpinionService;
import com.naturalnet.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/** Panel de administración: la entrada a productos, mensajes de soporte y opiniones. */
@Controller
public class AdminController {

    private final ProductoService productoService;
    private final MensajeContactoService mensajeService;
    private final OpinionService opinionService;

    public AdminController(ProductoService productoService, MensajeContactoService mensajeService,
                           OpinionService opinionService) {
        this.productoService = productoService;
        this.mensajeService = mensajeService;
        this.opinionService = opinionService;
    }

    @GetMapping("/admin")
    public String panel(Model model) {
        List<MensajeContacto> mensajes = mensajeService.listar();
        long mensajesNuevos = mensajes.stream().filter(m -> !m.isLeido()).count();

        model.addAttribute("productos", productoService.cantidad());
        model.addAttribute("categorias", productoService.categorias().size());
        model.addAttribute("mensajes", mensajes.size());
        model.addAttribute("mensajesNuevos", mensajesNuevos);
        model.addAttribute("opiniones", opinionService.cantidad());
        model.addAttribute("promedio", opinionService.promedio());
        return "admin";
    }
}
