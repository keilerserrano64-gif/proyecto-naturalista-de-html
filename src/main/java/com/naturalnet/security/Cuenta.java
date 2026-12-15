package com.naturalnet.security;

import com.naturalnet.entity.Cliente;
import com.naturalnet.entity.Personal;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * La persona que inició sesión: un administrador (tabla personal) o un cliente (tabla cliente).
 * La usa el AuthenticationManager en el login (POST /api/auth/login); después de entrar,
 * la API solo ve el JWT: el correo ("sub") y el rol ("roles").
 */
public class Cuenta implements UserDetails {

    public enum Tipo { ADMIN, CLIENTE }

    private final Long id;
    private final String nombre;
    private final String correo;
    private final String clave;
    private final Tipo tipo;
    private final LocalDate desde;

    public Cuenta(Long id, String nombre, String correo, String clave, Tipo tipo, LocalDate desde) {
        this.id = id;
        this.nombre = nombre;
        this.correo = correo;
        this.clave = clave;
        this.tipo = tipo;
        this.desde = desde;
    }

    public static Cuenta de(Personal p) {
        return new Cuenta(p.getId(), p.getNombre(), p.getCorreo(), p.getClave(), Tipo.ADMIN, p.getFechaAlta());
    }

    public static Cuenta de(Cliente c) {
        return new Cuenta(c.getId(), c.getNombre(), c.getCorreo(), c.getClave(), Tipo.CLIENTE, c.getFechaRegistro());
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

    public Tipo getTipo() {
        return tipo;
    }

    public boolean isAdmin() {
        return tipo == Tipo.ADMIN;
    }

    public LocalDate getDesde() {
        return desde;
    }

    /** ROLE_ADMIN o ROLE_CLIENTE: así SecurityConfig puede pedir hasRole("ADMIN") y JwtService pone el rol en el token. */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + tipo.name()));
    }

    @Override
    public String getPassword() {
        return clave;
    }

    @Override
    public String getUsername() {
        return correo;
    }
}
