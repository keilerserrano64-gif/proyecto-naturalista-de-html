package com.naturalnet.service;

import com.naturalnet.dto.ProductoRequest;
import com.naturalnet.exception.ResourceNotFoundException;
import com.naturalnet.repository.CategoriaRepository;
import com.naturalnet.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reglas del CRUD de productos con repositorios simulados (sin MySQL). */
class ProductoServiceCrudTest {

    private ProductoRepository productos;
    private CategoriaRepository categorias;
    private ProductoService service;

    @BeforeEach
    void preparar() {
        productos = mock(ProductoRepository.class);
        categorias = mock(CategoriaRepository.class);
        service = new ProductoService(productos, categorias);
    }

    private static ProductoRequest request(Long categoriaId) {
        ProductoRequest request = new ProductoRequest();
        request.setNombre("Té Verde");
        request.setDescripcion("Antioxidante natural.");
        request.setImagen("21.png");
        request.setCategoriaId(categoriaId);
        request.setPrecio(12000);
        request.setExistencias(25);
        return request;
    }

    @Test
    void crearConCategoriaInexistenteNoGuardaNada() {
        when(categorias.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException error = assertThrows(ResourceNotFoundException.class,
                () -> service.crear(request(99L)));
        assertEquals("Categoría no encontrada", error.getMessage());
        verify(productos, never()).save(any());
    }

    @Test
    void obtenerUnProductoQueNoExisteLanza404() {
        when(productos.findById(5L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.obtener(5L));
    }

    @Test
    void actualizarUnProductoQueNoExisteNoCreaOtro() {
        when(productos.findById(5L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.actualizar(5L, request(1L)));
        verify(productos, never()).save(any());
    }

    @Test
    void borrarUnProductoQueNoExisteLanza404() {
        when(productos.findById(5L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.borrar(5L));
        verify(productos, never()).delete(any());
    }
}
