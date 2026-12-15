package com.naturalnet.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Las validaciones del DTO de entrada del formulario de productos (sin arrancar Spring). */
class ProductoRequestTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void crearValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrar() {
        fabrica.close();
    }

    private static ProductoRequest valido() {
        ProductoRequest request = new ProductoRequest();
        request.setNombre("Té Verde");
        request.setDescripcion("Antioxidante natural.");
        request.setImagen("21.png");
        request.setCategoriaId(2L);
        request.setPrecio(12000);
        request.setExistencias(25);
        return request;
    }

    private static Set<String> camposConError(ProductoRequest request) {
        return validador.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void unProductoCompletoEsValido() {
        assertTrue(camposConError(valido()).isEmpty());
    }

    @Test
    void rechazaNombreVacioOSoloEspacios() {
        for (String nombre : new String[]{"", "   ", null}) {
            ProductoRequest request = valido();
            request.setNombre(nombre);
            assertEquals(Set.of("nombre"), camposConError(request));
        }
    }

    @Test
    void rechazaNombreDeMasDe100Caracteres() {
        ProductoRequest request = valido();
        request.setNombre("x".repeat(101));
        assertEquals(Set.of("nombre"), camposConError(request));
    }

    @Test
    void exigeUnaCategoria() {
        ProductoRequest request = valido();
        request.setCategoriaId(null);
        assertEquals(Set.of("categoriaId"), camposConError(request));
        request.setCategoriaId(0L);
        assertEquals(Set.of("categoriaId"), camposConError(request));
    }

    @Test
    void rechazaPrecioMuyBajoYExistenciasNegativas() {
        ProductoRequest request = valido();
        request.setPrecio(50);
        request.setExistencias(-1);
        assertEquals(Set.of("precio", "existencias"), camposConError(request));
    }

    @Test
    void sinPrecioNiExistenciasNoEsValido() {
        ProductoRequest request = valido();
        request.setPrecio(null);
        request.setExistencias(null);
        assertEquals(Set.of("precio", "existencias"), camposConError(request));
    }
}
