package com.naturalnet.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Un administrador de la tienda. Los correos y claves de los administradores
 * viven aquí, en la tabla personal, y no escritos en el código.
 * La clave se guarda cifrada con BCrypt, nunca tal cual.
 */
@Entity
@Table(name = "personal")
public class Personal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    /** Clave cifrada con BCrypt (60 caracteres). */
    @Column(nullable = false, length = 100)
    private String clave;

    @Column(nullable = false)
    private LocalDate fechaAlta;

    protected Personal() {
    }

    public Personal(String nombre, String correo, String claveCifrada) {
        this.nombre = nombre;
        this.correo = correo;
        this.clave = claveCifrada;
    }

    @PrePersist
    void registrarFecha() {
        fechaAlta = LocalDate.now();
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String claveCifrada) {
        this.clave = claveCifrada;
    }

    public LocalDate getFechaAlta() {
        return fechaAlta;
    }
}
