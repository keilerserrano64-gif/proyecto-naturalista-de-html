package com.naturalnet.controller;

import com.naturalnet.dto.ProductoResponse;
import com.naturalnet.exception.GlobalExceptionHandler;
import com.naturalnet.exception.ResourceNotFoundException;
import com.naturalnet.service.ProductoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas HTTP de la API de productos y del manejador global de errores (sin MySQL). */
class ProductoApiControllerTest {

    private ProductoService service;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        service = mock(ProductoService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ProductoApiController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void listaLosProductosEnJson() throws Exception {
        when(service.buscar("te", "tes")).thenReturn(List.of(
                new ProductoResponse(21L, "Té Verde", "Antioxidante natural.", "21.png", "tes", 12000, 25)));

        mvc.perform(get("/api/productos").param("buscar", "te").param("categoria", "tes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(21))
                .andExpect(jsonPath("$[0].nombre").value("Té Verde"))
                .andExpect(jsonPath("$[0].categoria").value("tes"))
                .andExpect(jsonPath("$[0].precio").value(12000))
                .andExpect(jsonPath("$[0].existencias").value(25));
    }

    @Test
    void productoInexistenteDa404ConProblemDetail() throws Exception {
        when(service.obtener(999L)).thenThrow(new ResourceNotFoundException("Producto no encontrado"));

        mvc.perform(get("/api/productos/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Producto no encontrado"))
                .andExpect(jsonPath("$.instance").value(startsWith("urn:uuid:")));
    }

    @Test
    void idQueNoEsNumeroDa400SinDetallesInternos() throws Exception {
        mvc.perform(get("/api/productos/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Un parámetro de ruta o consulta tiene un tipo inválido."))
                .andExpect(content().string(not(containsString("java.lang"))));
        verifyNoInteractions(service);
    }

    @Test
    void errorInesperadoDa500SinMostrarElMensajeInterno() throws Exception {
        when(service.obtener(1L)).thenThrow(new IllegalStateException("SELECT * FROM producto falló"));

        mvc.perform(get("/api/productos/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Error interno"))
                .andExpect(content().string(not(containsString("SELECT"))));
    }
}
