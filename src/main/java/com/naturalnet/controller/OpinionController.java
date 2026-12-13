package com.naturalnet.controller;

import com.naturalnet.model.Cuenta;
import com.naturalnet.model.Opinion;
import com.naturalnet.service.OpinionService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** "Tu perfil": el perfil, el formulario para opinar y la lista de opiniones con su promedio. */
@Controller
public class OpinionController {

    private final OpinionService service;

    public OpinionController(OpinionService service) {
        this.service = service;
    }

    @InitBinder("opinion")
    void camposDelFormulario(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "estrellas", "comentario");
    }

    @GetMapping("/opiniones")
    public String pagina(@AuthenticationPrincipal Cuenta usuario, Model model) {
        Opinion opinion = new Opinion();
        opinion.setNombre(usuario.getNombre());
        model.addAttribute("opinion", opinion);
        cargarOpiniones(model);
        return "da-tu-opinion";
    }

    @PostMapping("/opiniones")
    public String publicar(@Valid @ModelAttribute("opinion") Opinion opinion,
                           BindingResult errores, Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            cargarOpiniones(model);
            return "da-tu-opinion";
        }
        service.guardar(opinion);
        redirect.addFlashAttribute("aviso", "Gracias por tu opinión");
        return "redirect:/opiniones#opinar";
    }

    private void cargarOpiniones(Model model) {
        model.addAttribute("opiniones", service.listar());
        model.addAttribute("promedio", service.promedio());
        model.addAttribute("cantidad", service.cantidad());
    }
}
