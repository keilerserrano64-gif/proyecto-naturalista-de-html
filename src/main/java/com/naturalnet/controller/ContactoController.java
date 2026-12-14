package com.naturalnet.controller;

import com.naturalnet.dto.ContactoRequest;
import com.naturalnet.service.MensajeContactoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Soporte: formulario de contacto. Los mensajes se ven en Admin → Mensajes. */
@Controller
public class ContactoController {

    private final MensajeContactoService service;

    public ContactoController(MensajeContactoService service) {
        this.service = service;
    }

    @GetMapping("/contacto")
    public String formulario(Model model) {
        model.addAttribute("contacto", new ContactoRequest());
        return "contacto";
    }

    // El objeto se llama "contacto" y no "mensaje": si se llamara igual que el campo
    // "mensaje" del formulario, Spring intentaría convertir el texto en el objeto (error 400).
    @PostMapping("/contacto")
    public String enviar(@Valid @ModelAttribute("contacto") ContactoRequest contacto,
                         BindingResult errores, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            return "contacto";
        }
        service.guardar(contacto);
        redirect.addFlashAttribute("aviso", "Mensaje enviado, te responderemos pronto");
        return "redirect:/contacto";
    }
}
