package com.naturalnet.controller;

import com.naturalnet.model.Cuenta;
import com.naturalnet.model.CuentaForm;
import com.naturalnet.service.CuentaService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Administradores de la tienda (tabla personal): verlos, agregar uno nuevo y quitarlo. */
@Controller
@RequestMapping("/admin/personal")
public class AdminPersonalController {

    private final CuentaService cuentas;

    public AdminPersonalController(CuentaService cuentas) {
        this.cuentas = cuentas;
    }

    @InitBinder("cuenta")
    void camposDelFormulario(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "correo", "clave", "repetir");
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("cuenta", new CuentaForm());
        model.addAttribute("personal", cuentas.listarPersonal());
        return "admin-personal";
    }

    @PostMapping
    public String agregar(@Valid @ModelAttribute("cuenta") CuentaForm form, BindingResult errores,
                          Model model, RedirectAttributes redirect) {
        cuentas.validarNueva(form, errores);
        if (errores.hasErrors()) {
            model.addAttribute("personal", cuentas.listarPersonal());
            return "admin-personal";
        }
        cuentas.crearPersonal(form);
        redirect.addFlashAttribute("aviso", form.getNombre() + " ya es parte del personal.");
        return "redirect:/admin/personal";
    }

    @PostMapping("/{id}/borrar")
    public String borrar(@PathVariable("id") Long id, @AuthenticationPrincipal Cuenta usuario,
                         RedirectAttributes redirect) {
        String error = cuentas.borrarPersonal(id, usuario);
        if (error == null) {
            redirect.addFlashAttribute("aviso", "Se quitó del personal.");
        } else {
            redirect.addFlashAttribute("avisoError", error);
        }
        return "redirect:/admin/personal";
    }
}
