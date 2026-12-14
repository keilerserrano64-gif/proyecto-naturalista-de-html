package com.naturalnet.controller;

import com.naturalnet.dto.CambioClaveRequest;
import com.naturalnet.security.Cuenta;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Ajustes de la cuenta: ver los datos, cambiar la clave y cerrar sesión. */
@Controller
public class AjustesController {

    private final CuentaService cuentas;

    public AjustesController(CuentaService cuentas) {
        this.cuentas = cuentas;
    }

    @InitBinder("cambio")
    void camposDelFormulario(WebDataBinder binder) {
        binder.setAllowedFields("actual", "nueva", "repetir");
    }

    @GetMapping("/ajustes")
    public String ajustes(Model model) {
        model.addAttribute("cambio", new CambioClaveRequest());
        return "ajustes";
    }

    @PostMapping("/ajustes/clave")
    public String cambiarClave(@AuthenticationPrincipal Cuenta usuario,
                               @Valid @ModelAttribute("cambio") CambioClaveRequest form, BindingResult errores,
                               RedirectAttributes redirect) {
        if (form.getNueva() != null && !form.getNueva().equals(form.getRepetir())) {
            errores.rejectValue("repetir", "repetir", "Las claves no coinciden.");
        }
        if (!errores.hasErrors() && !cuentas.cambiarClave(usuario, form.getActual(), form.getNueva())) {
            errores.rejectValue("actual", "actual", "La clave actual no es correcta.");
        }
        if (errores.hasErrors()) {
            return "ajustes";
        }
        redirect.addFlashAttribute("aviso", "Clave cambiada.");
        return "redirect:/ajustes";
    }
}
