package com.naturalnet.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "opinion")
public class Opinion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false)
    private Integer estrellas;

    @Column(nullable = false, length = 300)
    private String comentario;

    @Column(nullable = false)
    private LocalDate fecha;

    protected Opinion() {
        // Constructor para JPA.
    }

    public Opinion(String nombre, Integer estrellas, String comentario) {
        setNombre(nombre);
        this.estrellas = estrellas;
        setComentario(comentario);
    }

    @PrePersist
    void registrarFecha() {
        fecha = LocalDate.now();
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre == null ? null : nombre.strip();
    }

    public Integer getEstrellas() {
        return estrellas;
    }

    public void setEstrellas(Integer estrellas) {
        this.estrellas = estrellas;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario == null ? null : comentario.strip();
    }

    public LocalDate getFecha() {
        return fecha;
    }
}
