package com.naturalnet.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Un producto dentro de una venta: cuántas unidades y a qué precio.
 * Se copian el nombre, la imagen y el precio del momento de la compra: si después el
 * producto cambia de precio o se borra, el pedido sigue mostrando lo que se pagó.
 */
@Entity
@Table(name = "detalle_venta")
public class DetalleVenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    /** Si el producto se borra de la tienda, aquí queda NULL (el detalle no se pierde). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Producto producto;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String imagen;

    @Column(name = "precio_unitario", nullable = false)
    private int precioUnitario;

    @Column(nullable = false)
    private int cantidad;

    protected DetalleVenta() {
        // Constructor para JPA.
    }

    DetalleVenta(Venta venta, Producto producto, int cantidad) {
        this.venta = venta;
        this.producto = producto;
        this.nombre = producto.getNombre();
        this.imagen = producto.getImagen();
        this.precioUnitario = producto.getPrecio();
        this.cantidad = cantidad;
    }

    public Long getId() {
        return id;
    }

    public Venta getVenta() {
        return venta;
    }

    /** null si el producto ya no existe en la tienda. */
    public Producto getProducto() {
        return producto;
    }

    public String getNombre() {
        return nombre;
    }

    public String getImagen() {
        return imagen;
    }

    public int getPrecioUnitario() {
        return precioUnitario;
    }

    public int getCantidad() {
        return cantidad;
    }

    public int getSubtotal() {
        return precioUnitario * cantidad;
    }
}
