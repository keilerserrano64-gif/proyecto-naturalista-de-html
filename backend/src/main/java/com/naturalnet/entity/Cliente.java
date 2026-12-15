package com.naturalnet.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** Una cuenta de cliente, creada por la misma persona en "Crear cuenta". La clave va cifrada con BCrypt. */
@Entity
@Table(name = "cliente")
public class Cliente {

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
    private LocalDate fechaRegistro;

    protected Cliente() {
    }

    public Cliente(String nombre, String correo, String claveCifrada) {
        this.nombre = nombre;
        this.correo = correo;
        this.clave = claveCifrada;
    }

    @PrePersist
    void registrarFecha() {
        fechaRegistro = LocalDate.now();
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

    public LocalDate getFechaRegistro() {
        return fechaRegistro;
    }
}
