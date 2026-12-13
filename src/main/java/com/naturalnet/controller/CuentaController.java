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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Entrar, crear cuenta de cliente y crear el primer administrador.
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
            return usuario.isAdmin() ? "redirect:/admin" : "redirect:/opiniones";
        }
        model.addAttribute("hayPersonal", cuentas.hayPersonal());
        return "login";
    }

    @GetMapping("/registro")
    public String registro(@AuthenticationPrincipal Cuenta usuario, Model model) {
        if (usuario != null) {
            return "redirect:/ajustes";
        }
        model.addAttribute("cuenta", new CuentaForm());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("cuenta") CuentaForm form, BindingResult errores,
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

    /** Solo existe mientras la tabla personal esté vacía: así se crea el primer administrador sin escribirlo en el código. */
    @GetMapping("/primer-admin")
    public String primerAdmin(Model model) {
        if (cuentas.hayPersonal()) {
            return "redirect:/login";
        }
        model.addAttribute("cuenta", new CuentaForm());
        return "primer-admin";
    }

    @PostMapping("/primer-admin")
    public String crearPrimerAdmin(@Valid @ModelAttribute("cuenta") CuentaForm form, BindingResult errores,
                                   RedirectAttributes redirect) {
        if (cuentas.hayPersonal()) {
            return "redirect:/login";
        }
        cuentas.validarNueva(form, errores);
        if (errores.hasErrors()) {
            return "primer-admin";
        }
        cuentas.crearPersonal(form);
        redirect.addFlashAttribute("aviso", "Administrador creado. Entra con ese correo y esa clave.");
        redirect.addFlashAttribute("correo", CuentaService.normalizar(form.getCorreo()));
        return "redirect:/login";
    }

    /** Un cliente que intenta abrir /admin (llega con el mismo método que la página pedida). */
    @RequestMapping("/sin-permiso")
    public String sinPermiso() {
        return "sin-permiso";
    }
}
