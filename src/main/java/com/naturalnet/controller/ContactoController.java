package com.naturalnet.controller;

import com.naturalnet.model.MensajeContacto;
import com.naturalnet.service.MensajeContactoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ContactoController {

    private final MensajeContactoService service;

    public ContactoController(MensajeContactoService service) {
        this.service = service;
    }

    @InitBinder("contacto")
    void camposDelFormulario(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "correo", "mensaje");
    }

    @GetMapping("/contacto")
    public String formulario(Model model) {
        model.addAttribute("contacto", new MensajeContacto());
        return "contacto";
    }

    // El objeto se llama "contacto" y no "mensaje": si se llamara igual que el campo
    // "mensaje" del formulario, Spring intentaría convertir el texto en un MensajeContacto (error 400).
    @PostMapping("/contacto")
    public String enviar(@Valid @ModelAttribute("contacto") MensajeContacto mensaje,
                         BindingResult errores, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            return "contacto";
        }
        service.guardar(mensaje);
        redirect.addFlashAttribute("aviso", "Mensaje enviado, te responderemos pronto");
        return "redirect:/contacto";
    }
}
