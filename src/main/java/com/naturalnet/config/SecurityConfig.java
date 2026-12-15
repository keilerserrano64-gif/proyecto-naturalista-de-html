package com.naturalnet.config;

import com.naturalnet.security.SecurityProblemHandlers;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/**
 * Seguridad con JWT, igual que en las sesiones 08 y 09 del curso.
 * <ul>
 *     <li>POST /api/auth/login revisa correo y clave (tablas personal y cliente) y devuelve un JWT.</li>
 *     <li>Cada petición protegida manda el token en el encabezado Authorization: Bearer ...</li>
 *     <li>No hay sesión ni cookies (STATELESS): el token lo guarda la página en localStorage.</li>
 *     <li>Roles: ADMIN (personal) y CLIENTE.</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {
    // Comprobación de la contraseña durante el login. Las cuentas salen de MySQL (CuentaService).
    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
        // Spring inyecta el directorio de usuarios (CuentaService) y el encoder que usará el proveedor.
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    // Firma del JWT al emitirlo y verificación al recibirlo.
    @Bean
    public SecretKey jwtKey(@Value("${naturalnet.jwt.secret}") String secret) {
        // La configuración recibe texto: UTF-8 lo convierte a los bytes usados por HS256.
        // No decodificamos Base64 ni modificamos el texto (por ejemplo, con trim).
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secret.isBlank() || bytes.length < 32) {
            throw new IllegalArgumentException("naturalnet.jwt.secret requiere texto no vacío de al menos 32 bytes UTF-8 (32 caracteres ASCII).");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey key) { return new NimbusJwtEncoder(new ImmutableSecret<>(key)); }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey key, @Value("${naturalnet.jwt.issuer}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        // Para observar la expiración en clase no damos margen adicional de reloj.
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(issuer),
                new JwtClaimValidator<Object>("exp", value -> value != null)));
        return decoder;
    }

    @Bean
    public JwtAuthenticationConverter roleConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    @Bean
    public UrlBasedCorsConfigurationSource corsSource(@Value("${naturalnet.cors.origin}") String origin) {
        CorsConfiguration policy = new CorsConfiguration();
        policy.setAllowedOrigins(List.of(origin));
        policy.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        policy.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        policy.setExposedHeaders(List.of("Location"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", policy);
        return source;
    }

    // Reglas de acceso que los filtros aplican antes de llegar al controller.
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityProblemHandlers errors,
            JwtAuthenticationConverter roleConverter, UrlBasedCorsConfigurationSource corsSource) throws Exception {
        return http
                // API con Bearer explícito: no autenticamos mediante cookies ni sesión.
                .cors(cors -> cors.configurationSource(corsSource))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(access -> access
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // Las páginas (HTML, CSS, JS e imágenes) son públicas: los datos privados
                        // los pide cada página a la API con su token.
                        .requestMatchers(HttpMethod.GET, "/", "/*.html", "/css/**", "/js/**", "/img/**", "/favicon.ico").permitAll()
                        .requestMatchers(HttpMethod.GET, PaginasConfig.direcciones()).permitAll()
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // Cuenta
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/me", "/api/cuenta").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/cuenta/clave").authenticated()
                        // Tienda pública: catálogo, opiniones y soporte
                        .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/**", "/api/categorias", "/api/categorias/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/opiniones", "/api/opiniones/resumen").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/contacto").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/opiniones").authenticated()
                        // Compras: solo clientes
                        .requestMatchers(HttpMethod.POST, "/api/ventas").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/api/ventas/mias").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.PUT, "/api/ventas/*/cancelar").hasRole("CLIENTE")
                        // Administración: solo el personal
                        .requestMatchers(HttpMethod.POST, "/api/productos").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/productos/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/productos/*", "/api/opiniones/*").hasRole("ADMIN")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(errors).accessDeniedHandler(errors))
                .oauth2ResourceServer(resource -> resource.jwt(jwt -> jwt.jwtAuthenticationConverter(roleConverter))
                        .authenticationEntryPoint(errors).accessDeniedHandler(errors))
                .build();
    }
}
