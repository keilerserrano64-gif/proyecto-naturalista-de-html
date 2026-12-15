package com.naturalnet.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Las páginas son HTML estático (carpeta static/) que piden los datos a la API con su token,
 * como el frontend de la sesión 09 del curso. Aquí solo se les da su dirección de siempre:
 * /productos muestra productos.html, /admin muestra admin.html, etc.
 * <p>
 * Las páginas son públicas: lo privado son los datos, y esos los protege la API con el JWT.
 * Quién puede ver cada página lo revisa js/comun.js (y si alguien se lo salta, la API responde 401/403).
 */
@Configuration
public class PaginasConfig implements WebMvcConfigurer {

    /** Dirección -> archivo de static/. También las usa SecurityConfig para dejarlas pasar. */
    static final String[][] PAGINAS = {
            {"/productos", "productos.html"},
            {"/productos/{id:\\d+}", "producto.html"},
            {"/sobre-nosotros", "sobre-nosotros.html"},
            {"/contacto", "contacto.html"},
            {"/opiniones", "da-tu-opinion.html"},
            {"/login", "login.html"},
            {"/invitado", "login.html"},
            {"/registro", "registro.html"},
            {"/ajustes", "ajustes.html"},
            {"/sin-permiso", "sin-permiso.html"},
            {"/carrito", "carrito.html"},
            {"/compra", "compra.html"},
            {"/compras", "compras.html"},
            {"/admin", "admin.html"},
            {"/admin/productos", "admin-productos.html"},
            {"/admin/productos/nuevo", "admin-producto-form.html"},
            {"/admin/productos/{id:\\d+}/editar", "admin-producto-form.html"},
            {"/admin/ventas", "admin-ventas.html"},
            {"/admin/mensajes", "admin-mensajes.html"},
            {"/admin/opiniones", "admin-opiniones.html"},
            {"/admin/personal", "admin-personal.html"},
    };

    /** Las direcciones de PAGINAS escritas como patrón de Spring Security (/productos/* ...). */
    static String[] direcciones() {
        String[] rutas = new String[PAGINAS.length];
        for (int i = 0; i < PAGINAS.length; i++) {
            rutas[i] = PAGINAS[i][0].replaceAll("\\{[^/]+}", "*");
        }
        return rutas;
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // "/" ya muestra static/index.html sin hacer nada.
        for (String[] pagina : PAGINAS) {
            registry.addViewController(pagina[0]).setViewName("forward:/" + pagina[1]);
        }
    }
}
