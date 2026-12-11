package com.naturalnet.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Una categoría de la tienda: vitaminas, tes o mieles.
 * La tabla "categoria" la crea Spring sola a partir de esta clase.
 */
@Entity
@Table(name = "categoria")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nombre corto que va en la URL: /productos?categoria=tes */
    @Column(nullable = false, unique = true, length = 40)
    private String clave;

    /** Nombre que se ve en la página: "Tés Naturales" */
    @Column(nullable = false, length = 80)
    private String nombre;

    public Categoria() {
    }

    public Categoria(String clave, String nombre) {
        this.clave = clave;
        this.nombre = nombre;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}
