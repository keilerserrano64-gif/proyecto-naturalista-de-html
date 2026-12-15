package com.naturalnet.service;

import com.naturalnet.entity.Cliente;
import com.naturalnet.security.Cuenta;
import com.naturalnet.dto.CuentaResponse;
import com.naturalnet.dto.PersonalResponse;
import com.naturalnet.dto.RegistroRequest;
import com.naturalnet.exception.CampoInvalidoException;
import com.naturalnet.entity.Personal;
import com.naturalnet.repository.ClienteRepository;
import com.naturalnet.repository.PersonalRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    /** Lo llama el AuthenticationManager en POST /api/auth/login para revisar el correo y la clave. */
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
     * Crea la cuenta de un cliente. Revisa lo que @Valid no puede: que las dos claves coincidan
     * y que el correo no esté usado (ni por un cliente ni por el personal).
     *
     * @throws CampoInvalidoException con el campo y el mensaje para mostrar en la página
     */
    @Transactional
    public CuentaResponse registrarCliente(RegistroRequest form) {
        if (!form.getClave().equals(form.getRepetir())) {
            throw new CampoInvalidoException("repetir", "Las claves no coinciden.");
        }
        if (correoEnUso(form.getCorreo())) {
            throw new CampoInvalidoException("correo", "Ya hay una cuenta con ese correo.");
        }
        Cliente cliente = clienteRepository.save(new Cliente(form.getNombre().strip(), normalizar(form.getCorreo()),
                cifrador.encode(form.getClave())));
        return new CuentaResponse(cliente.getNombre(), cliente.getCorreo(), "CLIENTE", cliente.getFechaRegistro(), null);
    }

    /** Los datos de la cuenta del token (el "sub" del JWT es el correo). */
    @Transactional
    public CuentaResponse datos(String correo) {
        Cuenta cuenta = loadUserByUsername(correo);
        String buscado = normalizar(correo);
        String foto = personalRepository.findByCorreo(buscado).map(Personal::getFoto)
                .or(() -> clienteRepository.findByCorreo(buscado).map(Cliente::getFoto))
                .orElse(null);
        return new CuentaResponse(cuenta.getNombre(), cuenta.getCorreo(), cuenta.getTipo().name(), cuenta.getDesde(), foto);
    }

    /**
     * Cambia (o quita, con null) la foto de perfil de la cuenta del token.
     *
     * @throws UsernameNotFoundException si la cuenta ya no existe
     */
    @Transactional
    public void cambiarFoto(String correo, String foto) {
        String buscado = normalizar(correo);
        Personal personal = personalRepository.findByCorreo(buscado).orElse(null);
        if (personal != null) {
            personal.setFoto(foto);
            return;
        }
        Cliente cliente = clienteRepository.findByCorreo(buscado)
                .orElseThrow(() -> new UsernameNotFoundException("No hay una cuenta con ese correo."));
        cliente.setFoto(foto);
    }

    public List<PersonalResponse> listarPersonal() {
        return personalRepository.findAllByOrderByNombreAsc().stream().map(PersonalResponse::desde).toList();
    }

    public long cantidadPersonal() {
        return personalRepository.count();
    }

    public long cantidadClientes() {
        return clienteRepository.count();
    }

    /**
     * Cambia la clave de la cuenta del token si la actual es correcta.
     *
     * @throws CampoInvalidoException si las claves nuevas no coinciden o la actual no es correcta
     */
    @Transactional
    public void cambiarClave(String correo, String actual, String nueva, String repetir) {
        if (!nueva.equals(repetir)) {
            throw new CampoInvalidoException("repetir", "Las claves no coinciden.");
        }
        String buscado = normalizar(correo);
        Personal personal = personalRepository.findByCorreo(buscado).orElse(null);
        if (personal != null) {
            if (!cifrador.matches(actual, personal.getClave())) {
                throw new CampoInvalidoException("actual", "La clave actual no es correcta.");
            }
            personal.setClave(cifrador.encode(nueva));
            return;
        }
        Cliente cliente = clienteRepository.findByCorreo(buscado)
                .orElseThrow(() -> new UsernameNotFoundException("No hay una cuenta con ese correo."));
        if (!cifrador.matches(actual, cliente.getClave())) {
            throw new CampoInvalidoException("actual", "La clave actual no es correcta.");
        }
        cliente.setClave(cifrador.encode(nueva));
    }
}
