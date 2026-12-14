package com.naturalnet.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Un administrador de la tienda. Los correos y claves de los administradores
 * viven aquí, en la tabla personal, y no escritos en el código.
 * No se crean desde la página: se insertan en MySQL, por ejemplo
 * INSERT INTO personal (nombre, correo, clave) VALUES ('Ana', 'ana@correo.com', 'MiClave123');
 * La clave se puede insertar tal cual: la aplicación la cifra con BCrypt (ver ClavesPersonal).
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

    /** Clave cifrada con BCrypt (60 caracteres). Si se insertó sin cifrar, la app la cifra. */
    @Column(nullable = false, length = 100)
    private String clave;

    // Con valor por defecto, para que el INSERT a mano no tenga que poner la fecha.
    @Column(nullable = false, columnDefinition = "DATE NOT NULL DEFAULT (CURRENT_DATE)")
    private LocalDate fechaAlta;

    protected Personal() {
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
