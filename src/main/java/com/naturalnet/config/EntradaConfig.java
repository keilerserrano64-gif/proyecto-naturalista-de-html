package com.naturalnet.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;

/**
 * Las páginas de la tienda (inicio, productos, autor y soporte) se pueden ver con cuenta
 * o como invitado. Quien llega por primera vez, sin ninguna de las dos, va primero a Entrar.
 * El botón "Entrar como invitado" (/invitado) marca la sesión como invitada.
 */
@Configuration
public class EntradaConfig implements WebMvcConfigurer {

    /** Nombre del dato de la sesión que dice que se eligió entrar como invitado. */
    public static final String INVITADO = "invitado";

    /** Páginas que el invitado puede ver (las mismas que SeguridadConfig deja sin cuenta). */
    static final String[] PAGINAS_DE_LA_TIENDA = {
            "/", "/productos", "/sobre-nosotros", "/contacto"
    };

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws IOException {
                if (tieneCuenta() || esInvitado(request)) {
                    return true;
                }
                response.sendRedirect(request.getContextPath() + "/login");
                return false;
            }
        }).addPathPatterns(PAGINAS_DE_LA_TIENDA);
    }

    private static boolean tieneCuenta() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion != null && autenticacion.isAuthenticated()
                && !(autenticacion instanceof AnonymousAuthenticationToken);
    }

    private static boolean esInvitado(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        return sesion != null && Boolean.TRUE.equals(sesion.getAttribute(INVITADO));
    }
}
