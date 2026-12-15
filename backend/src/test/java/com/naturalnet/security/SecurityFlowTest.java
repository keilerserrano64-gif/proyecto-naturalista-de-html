package com.naturalnet.security;

import com.naturalnet.config.SecurityConfig;
import com.naturalnet.controller.AdminApiController;
import com.naturalnet.controller.AuthController;
import com.naturalnet.controller.CuentaApiController;
import com.naturalnet.controller.ProductoApiController;
import com.naturalnet.controller.VentaApiController;
import com.naturalnet.dto.VentaResponse;
import com.naturalnet.exception.BusinessConflictException;
import com.naturalnet.exception.GlobalExceptionHandler;
import com.naturalnet.service.AuthService;
import com.naturalnet.service.CuentaService;
import com.naturalnet.service.JwtService;
import com.naturalnet.service.MensajeContactoService;
import com.naturalnet.service.OpinionService;
import com.naturalnet.service.ProductoService;
import com.naturalnet.service.VentaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Como SecurityFlowTest del curso: filtros reales, login real y firma real;
// servicios simulados, sin MySQL.
@SpringJUnitConfig(SecurityFlowTest.Config.class)
@WebAppConfiguration
@TestPropertySource(properties = {"naturalnet.cors.origin=http://127.0.0.1:5500",
        "naturalnet.jwt.secret=secret-key-naturalnet-tienda-naturista", "naturalnet.jwt.issuer=naturalnet-test",
        "naturalnet.jwt.ttl-seconds=900"})
class SecurityFlowTest {

    private static final String CLAVE_CIFRADA = new BCryptPasswordEncoder().encode("clave-de-prueba");

    @Configuration
    @EnableWebMvc
    @org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
    @Import({SecurityConfig.class, SecurityProblemHandlers.class, AuthController.class, CuentaApiController.class, AuthService.class,
            JwtService.class, ProductoApiController.class, VentaApiController.class, AdminApiController.class,
            GlobalExceptionHandler.class})
    static class Config {
        @Bean JsonMapper jsonMapper() { return JsonMapper.builder().build(); }
        @Bean CuentaService cuentaService() { return mock(CuentaService.class); }
        @Bean ProductoService productoService() { return mock(ProductoService.class); }
        @Bean VentaService ventaService() { return mock(VentaService.class); }
        @Bean MensajeContactoService mensajeContactoService() { return mock(MensajeContactoService.class); }
        @Bean OpinionService opinionService() { return mock(OpinionService.class); }
    }

    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy filters;
    @Autowired CuentaService cuentas;
    @Autowired ProductoService productos;
    @Autowired VentaService ventas;
    @Autowired JwtEncoder encoder;
    MockMvc mvc;
    JsonMapper mapper = JsonMapper.builder().build();

    @BeforeEach
    void preparar() {
        reset(cuentas, productos, ventas);
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filters).build();
        // Dos cuentas: una del personal (ADMIN) y una de cliente.
        when(cuentas.loadUserByUsername(anyString())).thenAnswer(invocacion -> switch ((String) invocacion.getArgument(0)) {
            case "admin@naturalnet.com" -> new Cuenta(1L, "Admin", "admin@naturalnet.com", CLAVE_CIFRADA,
                    Cuenta.Tipo.ADMIN, LocalDate.now());
            case "ana@example.com" -> new Cuenta(7L, "Ana", "ana@example.com", CLAVE_CIFRADA,
                    Cuenta.Tipo.CLIENTE, LocalDate.now());
            default -> throw new UsernameNotFoundException("No hay una cuenta con ese correo.");
        });
    }

    String login(String correo) throws Exception {
        var respuesta = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("{\"username\":\"" + correo + "\",\"password\":\"clave-de-prueba\"}"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900)).andReturn().getResponse();
        return "Bearer " + mapper.readTree(respuesta.getContentAsString()).get("accessToken").asText();
    }

    String firmado(String issuer, Instant vence) {
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().issuer(issuer).subject("ana@example.com").claim("roles", List.of("CLIENTE"))
                        .issuedAt(Instant.now().minusSeconds(600)).expiresAt(vence).build())).getTokenValue();
    }

    @Test
    void loginYMeUsanElCorreoYElRol() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", login("admin@naturalnet.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin@naturalnet.com"))
                .andExpect(jsonPath("$.roles[0]").value("ADMIN"));
        mvc.perform(get("/api/auth/me").header("Authorization", login("ana@example.com")))
                .andExpect(jsonPath("$.roles[0]").value("CLIENTE"));
    }

    @Test
    void credencialesMalasDan401Generico() throws Exception {
        for (String correo : List.of("ana@example.com", "nadie@example.com")) {
            mvc.perform(post("/api/auth/login").contentType("application/json")
                            .content("{\"username\":\"" + correo + "\",\"password\":\"otra-clave\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("Correo o clave incorrectos."));
        }
    }

    @Test
    void loginVacioDaErroresDeValidacion() throws Exception {
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.username").isArray());
    }

    @Test
    void elCatalogoEsPublico() throws Exception {
        when(productos.buscar(null, null)).thenReturn(List.of());
        mvc.perform(get("/api/productos")).andExpect(status().isOk());
    }

    @Test
    void sinTokenNoSeEscribeNiSeCompra() throws Exception {
        mvc.perform(post("/api/productos").contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        mvc.perform(delete("/api/productos/1")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/ventas").contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/ventas")).andExpect(status().isUnauthorized());
        verifyNoInteractions(productos, ventas);
    }

    @Test
    void elClienteNoAdministraYElPersonalNoCompra() throws Exception {
        String cliente = login("ana@example.com");
        mvc.perform(post("/api/productos").header("Authorization", cliente)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(put("/api/productos/1").header("Authorization", cliente)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/productos/1").header("Authorization", cliente)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/ventas").header("Authorization", cliente)).andExpect(status().isForbidden());

        String admin = login("admin@naturalnet.com");
        mvc.perform(post("/api/ventas").header("Authorization", admin).contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/ventas/mias").header("Authorization", admin)).andExpect(status().isForbidden());
        verifyNoInteractions(productos, ventas);
    }

    @Test
    void laFotoDePerfilEsDeLaCuentaDelToken() throws Exception {
        String foto = "data:image/jpeg;base64,/9j/4AAQSkZJRg==";
        mvc.perform(put("/api/cuenta/foto").contentType("application/json").content("{\"foto\":\"" + foto + "\"}"))
                .andExpect(status().isUnauthorized());
        String cliente = login("ana@example.com");
        mvc.perform(put("/api/cuenta/foto").header("Authorization", cliente).contentType("application/json")
                        .content("{\"foto\":\"data:text/html;base64,PHNjcmlwdD4=\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.foto").isArray());
        mvc.perform(put("/api/cuenta/foto").header("Authorization", cliente).contentType("application/json")
                        .content("{\"foto\":\"" + foto + "\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/cuenta/foto").header("Authorization", cliente)).andExpect(status().isNoContent());
        verify(cuentas).cambiarFoto("ana@example.com", foto);
        verify(cuentas).cambiarFoto("ana@example.com", null);
    }

    @Test
    void misComprasUsaElCorreoDelToken() throws Exception {
        when(ventas.misCompras("ana@example.com")).thenReturn(List.<VentaResponse>of());
        mvc.perform(get("/api/ventas/mias").header("Authorization", login("ana@example.com")))
                .andExpect(status().isOk());
        verify(ventas).misCompras("ana@example.com");
    }

    @Test
    void compraSinProductosNoLlegaAlServicio() throws Exception {
        mvc.perform(post("/api/ventas").header("Authorization", login("ana@example.com"))
                        .contentType("application/json")
                        .content("{\"direccion\":\"Calle 1\",\"telefono\":\"3001234567\",\"metodoPago\":\"CONTRA_ENTREGA\",\"productos\":[]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.productos").isArray());
        verify(ventas, org.mockito.Mockito.never()).comprar(anyString(), any());
    }

    @Test
    void tokenVencidoDeOtroEmisorOAlteradoFalla() throws Exception {
        for (String token : List.of(firmado("naturalnet-test", Instant.now().minusSeconds(60)),
                firmado("otro-emisor", Instant.now().plusSeconds(300)))) {
            mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        }
        String token = login("ana@example.com");
        int inicio = token.lastIndexOf('.') + 1;
        String alterado = token.substring(0, inicio) + (token.charAt(inicio) == 'A' ? 'B' : 'A') + token.substring(inicio + 1);
        mvc.perform(get("/api/auth/me").header("Authorization", alterado)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer malformado")).andExpect(status().isUnauthorized());
    }

    @Test
    void conflictoDeVentaDa409() throws Exception {
        doThrow(new BusinessConflictException("El pedido #1 ya no se puede cancelar."))
                .when(ventas).cancelarDelCliente(eq(1L), anyString());
        mvc.perform(put("/api/ventas/1/cancelar").header("Authorization", login("ana@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("El pedido #1 ya no se puede cancelar."));
    }

    @Test
    void corsRevisaElOrigenAntesDeAutenticar() throws Exception {
        String origen = "http://127.0.0.1:5500";
        mvc.perform(options("/api/auth/me").header("Origin", origen)
                        .header("Access-Control-Request-Method", "GET").header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", origen));
        mvc.perform(options("/api/auth/me").header("Origin", "http://127.0.0.1:5501")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden()).andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
