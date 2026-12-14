package com.naturalnet.controller;

import com.naturalnet.security.Cuenta;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Pone en todas las páginas a la persona que inició sesión, como ${usuario}
 * (null si nadie entró). Así el menú muestra "Entrar" o "Ajustes", y "Admin" solo al personal.
 */
@ControllerAdvice
public class UsuarioActual {

    @ModelAttribute("usuario")
    public Cuenta usuario(@AuthenticationPrincipal Cuenta cuenta) {
        return cuenta;
    }
}
