package com.naturalnet.service;

import com.naturalnet.entity.Cliente;
import com.naturalnet.security.Cuenta;
import com.naturalnet.dto.RegistroRequest;
import com.naturalnet.entity.Personal;
import com.naturalnet.repository.ClienteRepository;
import com.naturalnet.repository.PersonalRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;

import java.util.List;
import java.util.Locale;

/**
 * Cuentas de la tienda. Al iniciar sesión se busca el correo primero en la tabla
 * personal (administradores) y después en la tabla cliente.
 * Las claves se guardan cifradas con BCrypt. Los clientes se registran en la página;
 * el personal solo se agrega insertándolo en la base de datos.
 */
@Service
public class CuentaService implements UserDetailsService {

    private final PersonalRepository personalRepository;
    private final ClienteRepository clienteRepository;
    private final PasswordEncoder cifrador;

    public CuentaService(PersonalRepository personalRepository, ClienteRepository clienteRepository,
                         PasswordEncoder cifrador) {
        this.personalRepository = personalRepository;
        this.clienteRepository = clienteRepository;
        this.cifrador = cifrador;
    }

    /** Los correos se guardan y se buscan en minúsculas y sin espacios. */
    public static String normalizar(String correo) {
        return correo == null ? "" : correo.strip().toLowerCase(Locale.ROOT);
    }

    /** Lo llama Spring Security al iniciar sesión y al volver a abrir el navegador. */
    @Override
    @Transactional
    public Cuenta loadUserByUsername(String correo) throws UsernameNotFoundException {
        String buscado = normalizar(correo);
        return personalRepository.findByCorreo(buscado).map(this::cifrarSiHaceFalta).map(Cuenta::de)
                .or(() -> clienteRepository.findByCorreo(buscado).map(Cuenta::de))
                .orElseThrow(() -> new UsernameNotFoundException("No hay una cuenta con ese correo."));
    }

    /**
     * Los administradores se insertan a mano en MySQL con la clave tal cual (Workbench no sabe cifrar
     * con BCrypt). Aquí esa clave se cifra y se guarda cifrada, así no queda en texto plano.
     * Se hace al arrancar la aplicación (ver ClavesPersonal) y, por si acaso, al iniciar sesión.
     */
    @Transactional
    public Personal cifrarSiHaceFalta(Personal personal) {
        if (!estaCifrada(personal.getClave())) {
            personal.setClave(cifrador.encode(personal.getClave()));
        }
        return personal;
    }

    /** Cifra las claves del personal que alguien insertó sin cifrar. Devuelve cuántas cifró. */
    @Transactional
    public int cifrarClavesDelPersonal() {
        int cifradas = 0;
        for (Personal personal : personalRepository.findAll()) {
            if (!estaCifrada(personal.getClave())) {
                cifrarSiHaceFalta(personal);
                cifradas++;
            }
        }
        return cifradas;
    }

    /** Una clave cifrada con BCrypt siempre empieza con $2a$, $2b$ o $2y$ y tiene 60 caracteres. */
    private static boolean estaCifrada(String clave) {
        return clave != null && clave.length() == 60 && clave.matches("^\\$2[aby]\\$\\d{2}\\$.*");
    }

    public boolean correoEnUso(String correo) {
        String buscado = normalizar(correo);
        return personalRepository.existsByCorreo(buscado) || clienteRepository.existsByCorreo(buscado);
    }

    /**
     * Revisa lo que @Valid no puede: que las dos claves coincidan y que el correo no esté usado
     * (ni por un cliente ni por el personal). Los errores quedan en el formulario.
     */
    public void validarNueva(RegistroRequest form, BindingResult errores) {
        if (form.getClave() != null && !form.getClave().equals(form.getRepetir())) {
            errores.rejectValue("repetir", "repetir", "Las claves no coinciden.");
        }
        if (!errores.hasFieldErrors("correo") && correoEnUso(form.getCorreo())) {
            errores.rejectValue("correo", "correo", "Ya hay una cuenta con ese correo.");
        }
    }

    public void registrarCliente(RegistroRequest form) {
        clienteRepository.save(new Cliente(form.getNombre(), normalizar(form.getCorreo()),
                cifrador.encode(form.getClave())));
    }

    public List<Personal> listarPersonal() {
        return personalRepository.findAllByOrderByNombreAsc();
    }

    public long cantidadClientes() {
        return clienteRepository.count();
    }

    /** Cambia la clave si la actual es correcta. */
    @Transactional
    public boolean cambiarClave(Cuenta cuenta, String actual, String nueva) {
        if (cuenta.isAdmin()) {
            Personal p = personalRepository.findById(cuenta.getId()).orElse(null);
            if (p == null || !cifrador.matches(actual, p.getClave())) {
                return false;
            }
            p.setClave(cifrador.encode(nueva));
        } else {
            Cliente c = clienteRepository.findById(cuenta.getId()).orElse(null);
            if (c == null || !cifrador.matches(actual, c.getClave())) {
                return false;
            }
            c.setClave(cifrador.encode(nueva));
        }
        return true;
    }
}
