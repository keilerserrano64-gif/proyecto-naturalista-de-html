package com.naturalnet.controller;

import com.naturalnet.service.MensajeContactoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/mensajes")
public class AdminMensajeController {

    private final MensajeContactoService service;

    public AdminMensajeController(MensajeContactoService service) {
        this.service = service;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("mensajes", service.listar());
        return "admin-mensajes";
    }

    @PostMapping("/{id}/leido")
    public String marcarLeido(@PathVariable("id") Long id) {
        service.marcarLeido(id);
        return "redirect:/admin/mensajes";
    }

    @PostMapping("/{id}/borrar")
    public String borrar(@PathVariable("id") Long id) {
        service.borrar(id);
        return "redirect:/admin/mensajes";
    }
}
