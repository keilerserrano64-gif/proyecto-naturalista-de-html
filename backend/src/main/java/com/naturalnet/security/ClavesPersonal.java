package com.naturalnet.security;

import com.naturalnet.service.CuentaService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Al arrancar, cifra con BCrypt las claves del personal que se insertaron en MySQL sin cifrar.
 * Ejemplo: INSERT INTO personal (nombre, correo, clave) VALUES ('Ana', 'ana@correo.com', 'MiClave123');
 * Después de arrancar, en la tabla ya no se ve "MiClave123" sino "$2a$10$...".
 */
@Component
public class ClavesPersonal implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ClavesPersonal.class);

    private final CuentaService cuentas;

    public ClavesPersonal(CuentaService cuentas) {
        this.cuentas = cuentas;
    }

    @Override
    public void run(ApplicationArguments args) {
        int cifradas = cuentas.cifrarClavesDelPersonal();
        if (cifradas > 0) {
            log.info("Se cifraron {} clave(s) del personal que estaban sin cifrar.", cifradas);
        }
    }
}
