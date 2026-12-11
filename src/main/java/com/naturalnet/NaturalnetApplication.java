package com.naturalnet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de Naturalnet.
 *
 * Spring Boot arranca un servidor web en http://localhost:8080, se conecta a MySQL
 * y busca solo los controladores, servicios y repositorios dentro de com.naturalnet.
 */
@SpringBootApplication
public class NaturalnetApplication {

    public static void main(String[] args) {
        SpringApplication.run(NaturalnetApplication.class, args);
    }
}
