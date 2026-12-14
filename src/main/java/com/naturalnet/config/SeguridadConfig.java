package com.naturalnet.config;

import com.naturalnet.security.Cuenta;
import com.naturalnet.service.CuentaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.rememberme.JdbcTokenRepositoryImpl;
import org.springframework.security.web.authentication.rememberme.PersistentTokenBasedRememberMeServices;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

import javax.sql.DataSource;
import java.io.IOException;
import java.time.Duration;
import java.util.UUID;

/**
 * Quién puede entrar a cada página.
 * <ul>
 *     <li>Entrar (/login), Crear cuenta (/registro) y el botón de invitado (/invitado) siempre.</li>
 *     <li>Inicio, Productos, Autor y Soporte: con cuenta o como invitado
 *         (quien no eligió ninguna va primero a Entrar, ver EntradaConfig).</li>
 *     <li>GET /api/... (solo lectura) y Swagger UI: libres, como la tienda pública del curso.</li>
 *     <li>/admin/... solo el personal (tabla personal).</li>
 *     <li>Lo demás (Tu perfil, Ajustes): hace falta una cuenta.</li>
 * </ul>
 * La sesión queda abierta aunque se cierre la pestaña o el navegador: se guarda una
 * "ficha" en la tabla persistent_logins y la cookie dura un año. Solo se cierra
 * con "Cerrar sesión" en Ajustes.
 */
@Configuration
public class SeguridadConfig {

    private static final int UN_ANIO = (int) Duration.ofDays(365).toSeconds();

    @Bean
    public PasswordEncoder cifrador() {
        return new BCryptPasswordEncoder();
    }

    /** Las sesiones guardadas viven en MySQL, así no se pierden al reiniciar el servidor. */
    @Bean
    public PersistentTokenRepository sesionesGuardadas(DataSource dataSource) {
        // Misma tabla que usa Spring, pero con username de 120 para que quepa cualquier correo.
        new JdbcTemplate(dataSource).execute("""
                CREATE TABLE IF NOT EXISTS persistent_logins (
                    username VARCHAR(120) NOT NULL,
                    series VARCHAR(64) PRIMARY KEY,
                    token VARCHAR(64) NOT NULL,
                    last_used TIMESTAMP NOT NULL
                )""");
        JdbcTokenRepositoryImpl repositorio = new JdbcTokenRepositoryImpl();
        repositorio.setDataSource(dataSource);
        return repositorio;
    }

    /** CSS, JS e imágenes: sin revisar sesión (así no compiten por la cookie al abrir la página). */
    @Bean
    @Order(1)
    public SecurityFilterChain archivos(HttpSecurity http) throws Exception {
        http.securityMatcher("/css/**", "/js/**", "/img/**", "/favicon.ico")
                .authorizeHttpRequests(permisos -> permisos.anyRequest().permitAll())
                .requestCache(cache -> cache.disable())
                .securityContext(contexto -> contexto.disable())
                .sessionManagement(sesion -> sesion.disable());
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain paginas(HttpSecurity http, CuentaService cuentas,
                                       PersistentTokenRepository sesionesGuardadas) throws Exception {
        // La llave solo firma las sesiones de este arranque; las guardadas se revisan contra MySQL.
        String llave = UUID.randomUUID().toString();
        PersistentTokenBasedRememberMeServices recordar =
                new PersistentTokenBasedRememberMeServices(llave, cuentas, sesionesGuardadas);
        recordar.setAlwaysRemember(true);
        recordar.setTokenValiditySeconds(UN_ANIO);
        recordar.setCookieName("naturalnet_sesion");

        http.authorizeHttpRequests(permisos -> permisos
                        .requestMatchers("/login", "/registro", "/invitado", "/error").permitAll()
                        .requestMatchers(EntradaConfig.PAGINAS_DE_LA_TIENDA).permitAll()
                        // API de solo lectura (catálogo y resumen de opiniones) y su documentación.
                        .requestMatchers(HttpMethod.GET, "/api/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                // Guarda la página que se pidió para volver a ella después de entrar,
                // sin agregarle "?continue" a la dirección.
                .requestCache(cache -> cache.requestCache(paginaPedida()))
                .formLogin(login -> login
                        .loginPage("/login")
                        .usernameParameter("correo")
                        .passwordParameter("clave")
                        .successHandler(new DestinoSegunTipo())
                        .failureUrl("/login?error")
                        .permitAll())
                .rememberMe(recuerdo -> recuerdo.rememberMeServices(recordar).key(llave))
                .logout(salir -> salir
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?salio")
                        .deleteCookies("JSESSIONID", "naturalnet_sesion"))
                .exceptionHandling(errores -> errores.accessDeniedHandler(SeguridadConfig::sinPermiso));
        return http.build();
    }

    private static HttpSessionRequestCache paginaPedida() {
        HttpSessionRequestCache cache = new HttpSessionRequestCache();
        cache.setMatchingRequestParameterName(null);
        return cache;
    }

    /**
     * Si el formulario venía de una página vieja (su ficha de seguridad ya no vale, por ejemplo
     * después de reiniciar el servidor), se vuelve a esa página para enviarlo de nuevo.
     * Si es un cliente entrando a /admin, se muestra "Solo para el personal".
     */
    private static void sinPermiso(HttpServletRequest request, HttpServletResponse response,
                                   AccessDeniedException error) throws IOException, ServletException {
        if (error instanceof CsrfException) {
            String anterior = request.getHeader("Referer");
            String base = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort() + "/";
            response.sendRedirect(anterior != null && anterior.startsWith(base) ? anterior : "/");
            return;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/sin-permiso").forward(request, response);
    }

    /**
     * Después de entrar: vuelve a la página que se pidió (por ejemplo, el inicio);
     * si se entró directo a /login, el personal va al panel y el cliente al inicio.
     */
    static class DestinoSegunTipo extends SavedRequestAwareAuthenticationSuccessHandler {
        @Override
        protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response,
                                            Authentication autenticacion) {
            boolean esAdmin = autenticacion.getPrincipal() instanceof Cuenta cuenta && cuenta.isAdmin();
            return esAdmin ? "/admin" : "/";
        }
    }
}
