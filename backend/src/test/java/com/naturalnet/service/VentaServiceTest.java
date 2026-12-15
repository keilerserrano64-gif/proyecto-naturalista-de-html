package com.naturalnet.service;

import com.naturalnet.dto.CompraRequest;
import com.naturalnet.dto.ItemCompra;
import com.naturalnet.dto.VentaResponse;
import com.naturalnet.entity.Categoria;
import com.naturalnet.entity.Cliente;
import com.naturalnet.entity.EstadoVenta;
import com.naturalnet.entity.MetodoPago;
import com.naturalnet.entity.Producto;
import com.naturalnet.entity.Venta;
import com.naturalnet.exception.CompraNoValidaException;
import com.naturalnet.exception.ResourceNotFoundException;
import com.naturalnet.repository.ClienteRepository;
import com.naturalnet.repository.ProductoRepository;
import com.naturalnet.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Reglas de las ventas con repositorios simulados (sin MySQL).
 * El cliente llega como el correo del JWT ("sub") y el carrito llega en el CompraRequest.
 */
class VentaServiceTest {

    private VentaRepository ventas;
    private ProductoRepository productos;
    private ClienteRepository clientes;
    private VentaService service;
    private Cliente ana;

    @BeforeEach
    void preparar() {
        ventas = mock(VentaRepository.class);
        productos = mock(ProductoRepository.class);
        clientes = mock(ClienteRepository.class);
        service = new VentaService(ventas, productos, clientes);

        ana = new Cliente("Ana", "ana@example.com", "clave-cifrada");
        ReflectionTestUtils.setField(ana, "id", 7L);
        when(clientes.findByCorreo("ana@example.com")).thenReturn(Optional.of(ana));
        when(ventas.save(any(Venta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    static Producto producto(long id, String nombre, int precio, int existencias) {
        Producto producto = new Producto(nombre, "Descripción", id + ".png", new Categoria("tes", "Tés"), precio, existencias);
        ReflectionTestUtils.setField(producto, "id", id);
        return producto;
    }

    private static CompraRequest datos(ItemCompra... carrito) {
        CompraRequest datos = new CompraRequest();
        datos.setDireccion("  Calle 10 # 20-30  ");
        datos.setTelefono("3001234567");
        datos.setMetodoPago(MetodoPago.CONTRA_ENTREGA);
        datos.setProductos(List.of(carrito));
        return datos;
    }

    @Test
    void comprarDescuentaExistenciasYCalculaElTotal() {
        Producto teVerde = producto(21, "Té Verde", 12000, 10);
        Producto miel = producto(41, "Miel de Abeja", 22000, 1);
        when(productos.findAllParaVender(anyCollection())).thenReturn(List.of(teVerde, miel));

        VentaResponse venta = service.comprar("ana@example.com",
                datos(new ItemCompra(21L, 2), new ItemCompra(41L, 1)));

        assertEquals(46000, venta.total());
        assertEquals(3, venta.unidades());
        assertEquals("Calle 10 # 20-30", venta.direccion());
        assertEquals(EstadoVenta.PENDIENTE, venta.estado());
        assertEquals(8, teVerde.getExistencias());
        assertEquals(0, miel.getExistencias());
    }

    @Test
    void siNoAlcanzanLasUnidadesNoSeVendeNada() {
        Producto teVerde = producto(21, "Té Verde", 12000, 10);
        Producto miel = producto(41, "Miel de Abeja", 22000, 1);
        when(productos.findAllParaVender(anyCollection())).thenReturn(List.of(teVerde, miel));

        CompraNoValidaException error = assertThrows(CompraNoValidaException.class, () -> service.comprar(
                "ana@example.com", datos(new ItemCompra(21L, 2), new ItemCompra(41L, 3))));

        assertEquals("Solo quedan 1 unidades de Miel de Abeja. Cambia la cantidad en el carrito.", error.getMessage());
        verify(ventas, never()).save(any());
        assertEquals(10, teVerde.getExistencias());
    }

    @Test
    void elMismoProductoDosVecesSeSuma() {
        Producto teVerde = producto(21, "Té Verde", 12000, 10);
        when(productos.findAllParaVender(anyCollection())).thenReturn(List.of(teVerde));

        VentaResponse venta = service.comprar("ana@example.com",
                datos(new ItemCompra(21L, 2), new ItemCompra(21L, 3)));

        assertEquals(60000, venta.total());
        assertEquals(5, teVerde.getExistencias());
    }

    @Test
    void elPersonalNoCompra() {
        assertThrows(CompraNoValidaException.class,
                () -> service.comprar("admin@naturalnet.com", datos(new ItemCompra(21L, 1))));
        verify(ventas, never()).save(any());
    }

    @Test
    void conElCarritoVacioNoSeCompra() {
        assertThrows(CompraNoValidaException.class, () -> service.comprar("ana@example.com", datos()));
        verify(ventas, never()).save(any());
    }

    @Test
    void cancelarDevuelveLasUnidades() {
        Venta venta = ventaDeAna(EstadoVenta.PENDIENTE);

        service.cambiarEstado(1L, EstadoVenta.CANCELADA);

        assertEquals(EstadoVenta.CANCELADA, venta.getEstado());
        verify(productos).devolverExistencias(21L, 2);
    }

    @Test
    void unaVentaCanceladaNoSeReabre() {
        ventaDeAna(EstadoVenta.CANCELADA);

        assertThrows(CompraNoValidaException.class, () -> service.cambiarEstado(1L, EstadoVenta.ENVIADA));
        verify(productos, never()).devolverExistencias(anyLong(), anyInt());
    }

    @Test
    void unClienteNoPuedeCancelarElPedidoDeOtro() {
        ventaDeAna(EstadoVenta.PENDIENTE);
        Cliente luis = new Cliente("Luis", "luis@example.com", "clave-cifrada");
        ReflectionTestUtils.setField(luis, "id", 99L);
        when(clientes.findByCorreo("luis@example.com")).thenReturn(Optional.of(luis));

        assertThrows(ResourceNotFoundException.class, () -> service.cancelarDelCliente(1L, "luis@example.com"));
        verify(productos, never()).devolverExistencias(anyLong(), anyInt());
    }

    @Test
    void unPedidoEnviadoYaNoLoCancelaElCliente() {
        ventaDeAna(EstadoVenta.ENVIADA);

        assertThrows(CompraNoValidaException.class, () -> service.cancelarDelCliente(1L, "ana@example.com"));
    }

    private Venta ventaDeAna(EstadoVenta estado) {
        Venta venta = new Venta(ana, MetodoPago.TRANSFERENCIA, "Calle 1", "3001234567");
        venta.agregar(producto(21, "Té Verde", 12000, 8), 2);
        venta.setEstado(estado);
        when(ventas.findWithDetallesById(1L)).thenReturn(Optional.of(venta));
        return venta;
    }
}
