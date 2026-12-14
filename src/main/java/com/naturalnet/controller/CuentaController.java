package com.naturalnet.controller;

import com.naturalnet.config.EntradaConfig;
import com.naturalnet.security.Cuenta;
import com.naturalnet.dto.RegistroRequest;
import com.naturalnet.service.CuentaService;
import jakarta.servlet.http.HttpSession;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Entrar y crear cuenta de cliente. Los administradores no se crean desde la página:
 * se insertan directamente en la tabla personal de MySQL (ver sql/naturalnet.sql).
 * El POST de /login y el de /logout los atiende Spring Security (ver SeguridadConfig).
 */
@Controller
public class CuentaController {

    private final CuentaService cuentas;

    public CuentaController(CuentaService cuentas) {
        this.cuentas = cuentas;
    }

    @InitBinder("cuenta")
    void camposDelFormulario(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "correo", "clave", "repetir");
    }

    @GetMapping("/login")
    public String entrar(@AuthenticationPrincipal Cuenta usuario, Model model) {
        if (usuario != null) {
            return usuario.isAdmin() ? "redirect:/admin" : "redirect:/";
        }
        return "login";
    }

    /** "Entrar como invitado": ver la tienda sin cuenta (Tu perfil y Admin siguen pidiendo entrar). */
    @GetMapping("/invitado")
    public String invitado(HttpSession sesion) {
        sesion.setAttribute(EntradaConfig.INVITADO, true);
        return "redirect:/";
    }

    @GetMapping("/registro")
    public String registro(@AuthenticationPrincipal Cuenta usuario, Model model) {
        if (usuario != null) {
            return "redirect:/ajustes";
        }
        model.addAttribute("cuenta", new RegistroRequest());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("cuenta") RegistroRequest form, BindingResult errores,
                            RedirectAttributes redirect) {
        cuentas.validarNueva(form, errores);
        if (errores.hasErrors()) {
            return "registro";
        }
        cuentas.registrarCliente(form);
        redirect.addFlashAttribute("aviso", "Cuenta creada. Ya puedes entrar con tu correo y tu clave.");
        redirect.addFlashAttribute("correo", CuentaService.normalizar(form.getCorreo()));
        return "redirect:/login";
    }

    /** Un cliente que intenta abrir /admin (llega con el mismo método que la página pedida). */
    @RequestMapping("/sin-permiso")
    public String sinPermiso() {
        return "sin-permiso";
    }
}
