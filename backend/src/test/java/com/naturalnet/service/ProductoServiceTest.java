package com.naturalnet.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas del buscador sin tildes (no necesitan la base de datos). */
class ProductoServiceTest {

    @Test
    void normalizarQuitaTildesYMayusculas() {
        assertEquals("te verde", ProductoService.normalizar("  Té Verde "));
        assertEquals("", ProductoService.normalizar(null));
    }

    @Test
    void teEncuentraTeVerde() {
        assertTrue(ProductoService.coincide("Té Verde", "te"));
        assertTrue(ProductoService.coincide("Té Verde", "verde"));
    }

    @Test
    void buscaPorComienzoDePalabra() {
        assertFalse(ProductoService.coincide("Contiene antioxidantes", "te"));
        assertTrue(ProductoService.coincide("Vitamina C", "vitamina c"));
        assertFalse(ProductoService.coincide("Vitamina A", "vitamina c"));
    }
}
