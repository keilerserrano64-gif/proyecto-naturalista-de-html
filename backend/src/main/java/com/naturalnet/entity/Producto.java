package com.naturalnet.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Un producto de la tienda naturista.
 * La tabla "producto" la crea Spring sola, con la llave foránea categoria_id hacia "categoria".
 */
@Entity
@Table(name = "producto")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 500)
    private String descripcion;

    /** Nombre del archivo en frontend/img/productos, por ejemplo 12.png */
    @Column(nullable = false, length = 100)
    private String imagen;

    @ManyToOne(optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    /** Precio en pesos colombianos, sin decimales: 25000 = $ 25.000 */
    @Column(nullable = false)
    private int precio;

    /** Unidades que quedan en bodega. Con 0 el producto sale como "Agotado". */
    @Column(nullable = false)
    private int existencias;

    protected Producto() {
        // Constructor para JPA.
    }

    public Producto(String nombre, String descripcion, String imagen, Categoria categoria,
                    int precio, int existencias) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.imagen = imagen;
        this.categoria = categoria;
        this.precio = precio;
        this.existencias = existencias;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public int getPrecio() {
        return precio;
    }

    public void setPrecio(int precio) {
        this.precio = precio;
    }

    public int getExistencias() {
        return existencias;
    }

    public void setExistencias(int existencias) {
        this.existencias = existencias;
    }

    public boolean isAgotado() {
        return existencias <= 0;
    }

    /** Resta lo que se vendió. Quien llama ya revisó que alcanza. */
    public void descontar(int cantidad) {
        if (cantidad > existencias) {
            throw new IllegalArgumentException("No hay suficientes existencias de " + nombre);
        }
        existencias -= cantidad;
    }

    /** Devuelve a la bodega las unidades de una venta cancelada. */
    public void devolver(int cantidad) {
        existencias += cantidad;
    }
}
