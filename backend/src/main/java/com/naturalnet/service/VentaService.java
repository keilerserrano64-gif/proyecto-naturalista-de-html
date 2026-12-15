package com.naturalnet.service;

import com.naturalnet.dto.CompraRequest;
import com.naturalnet.dto.ItemCompra;
import com.naturalnet.dto.ResumenVentasResponse;
import com.naturalnet.dto.VentaResponse;
import com.naturalnet.entity.Cliente;
import com.naturalnet.entity.DetalleVenta;
import com.naturalnet.entity.EstadoVenta;
import com.naturalnet.entity.Producto;
import com.naturalnet.entity.Venta;
import com.naturalnet.exception.CompraNoValidaException;
import com.naturalnet.exception.ResourceNotFoundException;
import com.naturalnet.repository.ClienteRepository;
import com.naturalnet.repository.ProductoRepository;
import com.naturalnet.repository.VentaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Ventas: convertir el carrito en un pedido, "Mis compras" del cliente y la lista del personal.
 * Al vender se descuentan las existencias; al cancelar, vuelven a la bodega.
 * El cliente se identifica con el correo del JWT ("sub"), nunca con un id que mande el navegador.
 */
@Service
@Transactional(readOnly = true)
public class VentaService {

    private final VentaRepository ventaRepository;
    private final ProductoRepository productoRepository;
    private final ClienteRepository clienteRepository;

    public VentaService(VentaRepository ventaRepository, ProductoRepository productoRepository,
                        ClienteRepository clienteRepository) {
        this.ventaRepository = ventaRepository;
        this.productoRepository = productoRepository;
        this.clienteRepository = clienteRepository;
    }

    /**
     * Crea el pedido con los productos del carrito. Todo pasa en una sola transacción:
     * si un producto no alcanza, no se guarda nada y no se descuenta nada.
     * El carrito lo vacía la página cuando recibe la respuesta 201.
     *
     * @param correo el "sub" del JWT del cliente
     * @throws CompraNoValidaException con el motivo para el cliente (carrito vacío, agotado...)
     */
    @Transactional
    public VentaResponse comprar(String correo, CompraRequest datos) {
        // Si el mismo producto viene dos veces, se suman sus unidades.
        Map<Long, Integer> pedido = new LinkedHashMap<>();
        if (datos.getProductos() != null) {
            for (ItemCompra item : datos.getProductos()) {
                pedido.merge(item.productoId(), item.cantidad(), Integer::sum);
            }
        }
        if (pedido.isEmpty()) {
            throw new CompraNoValidaException("Tu carrito está vacío.");
        }
        Cliente cliente = cliente(correo);

        // SELECT ... FOR UPDATE: nadie más cambia estas existencias hasta terminar.
        Map<Long, Producto> productos = productoRepository.findAllParaVender(pedido.keySet()).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        // Primero se revisa todo el carrito; solo si todo alcanza se descuenta.
        for (Map.Entry<Long, Integer> entrada : pedido.entrySet()) {
            Producto producto = productos.get(entrada.getKey());
            int cantidad = entrada.getValue();
            if (producto == null) {
                throw new CompraNoValidaException("Un producto de tu carrito ya no está en la tienda. Revisa el carrito.");
            }
            if (producto.isAgotado()) {
                throw new CompraNoValidaException(producto.getNombre() + " se agotó. Quítalo del carrito para seguir.");
            }
            if (cantidad > producto.getExistencias()) {
                throw new CompraNoValidaException("Solo quedan " + producto.getExistencias() + " unidades de "
                        + producto.getNombre() + ". Cambia la cantidad en el carrito.");
            }
        }

        Venta venta = new Venta(cliente, datos.getMetodoPago(), datos.getDireccion().trim(), datos.getTelefono().trim());
        for (Map.Entry<Long, Integer> entrada : pedido.entrySet()) {
            Producto producto = productos.get(entrada.getKey());
            producto.descontar(entrada.getValue());
            venta.agregar(producto, entrada.getValue());
        }
        return VentaResponse.desde(ventaRepository.save(venta));
    }

    /** Los pedidos del cliente del token, el más nuevo primero. */
    public List<VentaResponse> misCompras(String correo) {
        return ventaRepository.findByClienteIdOrderByIdDesc(cliente(correo).getId()).stream()
                .map(VentaResponse::desde).toList();
    }

    /** El cliente cancela su pedido, solo si todavía está pendiente. */
    @Transactional
    public VentaResponse cancelarDelCliente(Long ventaId, String correo) {
        Venta venta = buscar(ventaId);
        if (!venta.getCliente().getId().equals(cliente(correo).getId())) {
            // Para el cliente, un pedido ajeno "no existe".
            throw new ResourceNotFoundException("Pedido no encontrado");
        }
        if (venta.getEstado() != EstadoVenta.PENDIENTE) {
            throw new CompraNoValidaException("El pedido #" + ventaId + " ya no se puede cancelar (estado: "
                    + venta.getEstado().getTexto() + "). Si necesitas ayuda, escríbenos en Soporte.");
        }
        cancelar(venta);
        return VentaResponse.desde(venta);
    }

    // ---------- Personal ----------

    public List<VentaResponse> todas() {
        return ventaRepository.findAllByOrderByIdDesc().stream().map(VentaResponse::desde).toList();
    }

    /** El personal cambia el estado. Cancelar devuelve las unidades; una venta cancelada no se reabre. */
    @Transactional
    public VentaResponse cambiarEstado(Long ventaId, EstadoVenta nuevo) {
        Venta venta = buscar(ventaId);
        if (venta.getEstado() == nuevo) {
            return VentaResponse.desde(venta);
        }
        if (venta.getEstado() == EstadoVenta.CANCELADA) {
            throw new CompraNoValidaException("El pedido #" + ventaId + " está cancelado y no se puede reabrir.");
        }
        if (nuevo == EstadoVenta.CANCELADA) {
            cancelar(venta);
        } else {
            venta.setEstado(nuevo);
        }
        return VentaResponse.desde(venta);
    }

    public ResumenVentasResponse resumen() {
        return new ResumenVentasResponse(ventaRepository.count(),
                ventaRepository.countByEstado(EstadoVenta.PENDIENTE),
                ventaRepository.totalVendido());
    }

    private Cliente cliente(String correo) {
        return clienteRepository.findByCorreo(CuentaService.normalizar(correo))
                .orElseThrow(() -> new CompraNoValidaException("Las compras se hacen con una cuenta de cliente."));
    }

    private Venta buscar(Long ventaId) {
        return ventaRepository.findWithDetallesById(ventaId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado"));
    }

    /** Devuelve a la bodega las unidades (si el producto sigue existiendo) y marca la venta cancelada. */
    private void cancelar(Venta venta) {
        for (DetalleVenta detalle : venta.getDetalles()) {
            if (detalle.getProducto() != null) {
                productoRepository.devolverExistencias(detalle.getProducto().getId(), detalle.getCantidad());
            }
        }
        venta.setEstado(EstadoVenta.CANCELADA);
    }
}
