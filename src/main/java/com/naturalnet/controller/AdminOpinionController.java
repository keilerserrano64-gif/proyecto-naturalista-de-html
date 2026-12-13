package com.naturalnet.controller;

import com.naturalnet.service.OpinionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/opiniones")
public class AdminOpinionController {

    private final OpinionService service;

    public AdminOpinionController(OpinionService service) {
        this.service = service;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("opiniones", service.listar());
        model.addAttribute("promedio", service.promedio());
        return "admin-opiniones";
    }

    @PostMapping("/{id}/borrar")
    public String borrar(@PathVariable("id") Long id, RedirectAttributes redirect) {
        service.borrar(id);
        redirect.addFlashAttribute("aviso", "Opinión borrada");
        return "redirect:/admin/opiniones";
    }
}
