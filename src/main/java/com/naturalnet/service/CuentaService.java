package com.naturalnet.service;

import com.naturalnet.model.Cliente;
import com.naturalnet.model.Cuenta;
import com.naturalnet.model.CuentaForm;
import com.naturalnet.model.Personal;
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
 * Las claves se guardan cifradas con BCrypt.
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
    public Cuenta loadUserByUsername(String correo) throws UsernameNotFoundException {
        String buscado = normalizar(correo);
        return personalRepository.findByCorreo(buscado).map(Cuenta::de)
                .or(() -> clienteRepository.findByCorreo(buscado).map(Cuenta::de))
                .orElseThrow(() -> new UsernameNotFoundException("No hay una cuenta con ese correo."));
    }

    public boolean correoEnUso(String correo) {
        String buscado = normalizar(correo);
        return personalRepository.existsByCorreo(buscado) || clienteRepository.existsByCorreo(buscado);
    }

    /**
     * Revisa lo que @Valid no puede: que las dos claves coincidan y que el correo no esté usado
     * (ni por un cliente ni por el personal). Los errores quedan en el formulario.
     */
    public void validarNueva(CuentaForm form, BindingResult errores) {
        if (form.getClave() != null && !form.getClave().equals(form.getRepetir())) {
            errores.rejectValue("repetir", "repetir", "Las claves no coinciden.");
        }
        if (!errores.hasFieldErrors("correo") && correoEnUso(form.getCorreo())) {
            errores.rejectValue("correo", "correo", "Ya hay una cuenta con ese correo.");
        }
    }

    public void registrarCliente(CuentaForm form) {
        clienteRepository.save(new Cliente(form.getNombre(), normalizar(form.getCorreo()),
                cifrador.encode(form.getClave())));
    }

    public void crearPersonal(CuentaForm form) {
        personalRepository.save(new Personal(form.getNombre(), normalizar(form.getCorreo()),
                cifrador.encode(form.getClave())));
    }

    public boolean hayPersonal() {
        return personalRepository.count() > 0;
    }

    public List<Personal> listarPersonal() {
        return personalRepository.findAllByOrderByNombreAsc();
    }

    public long cantidadClientes() {
        return clienteRepository.count();
    }

    /**
     * Quita a alguien del personal. No deja borrarse a uno mismo, así siempre
     * queda al menos un administrador que pueda entrar.
     *
     * @return el aviso para mostrar en la página
     */
    @Transactional
    public String borrarPersonal(Long id, Cuenta quienBorra) {
        if (id.equals(quienBorra.getId()) && quienBorra.isAdmin()) {
            return "No puedes quitarte a ti mismo del personal.";
        }
        if (!personalRepository.existsById(id)) {
            return "Esa persona ya no está en el personal.";
        }
        personalRepository.deleteById(id);
        return null;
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
