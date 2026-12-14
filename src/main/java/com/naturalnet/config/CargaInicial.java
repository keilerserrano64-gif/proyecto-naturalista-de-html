package com.naturalnet.config;

import com.naturalnet.entity.Categoria;
import com.naturalnet.entity.Producto;
import com.naturalnet.repository.CategoriaRepository;
import com.naturalnet.repository.ProductoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Llena la base de datos la primera vez que arranca el proyecto.
 *
 * Si la tabla producto está vacía, crea las 3 categorías y guarda los productos
 * de datos/productos.txt. Si ya hay productos, no hace nada.
 * Así nadie tiene que llenar la base a mano.
 */
@Component
public class CargaInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    private static final String ARCHIVO = "datos/productos.txt";

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CargaInicial(CategoriaRepository categoriaRepository, ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Override
    @Transactional
    public void run(String... args) throws IOException {
        if (productoRepository.count() > 0) {
            return;
        }

        Map<String, Categoria> categorias = crearCategorias();
        List<Producto> productos = leerProductos(categorias);
        productoRepository.saveAll(productos);

        log.info("Carga inicial: {} categorías y {} productos guardados en la base de datos.",
                categorias.size(), productos.size());
    }

    /** Crea las 3 categorías, o usa las que ya existan con esa clave. */
    private Map<String, Categoria> crearCategorias() {
        Map<String, String> nombres = new LinkedHashMap<>();
        nombres.put("vitaminas", "Vitaminas y Minerales");
        nombres.put("tes", "Tés Naturales");
        nombres.put("mieles", "Mieles y Endulzantes");

        Map<String, Categoria> categorias = new LinkedHashMap<>();
        for (Map.Entry<String, String> entrada : nombres.entrySet()) {
            String clave = entrada.getKey();
            Categoria categoria = categoriaRepository.findByClave(clave)
                    .orElseGet(() -> categoriaRepository.save(new Categoria(clave, entrada.getValue())));
            categorias.put(clave, categoria);
        }
        return categorias;
    }

    /**
     * Lee productos.txt línea por línea. Cada línea es: categoria|nombre|imagen|descripcion
     * Las líneas vacías y las que empiezan con # se saltan.
     */
    private List<Producto> leerProductos(Map<String, Categoria> categorias) throws IOException {
        List<Producto> productos = new ArrayList<>();
        ClassPathResource archivo = new ClassPathResource(ARCHIVO);

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {
            String linea;
            int numero = 0;
            while ((linea = lector.readLine()) != null) {
                numero++;
                linea = linea.replace("﻿", "").trim();
                if (linea.isEmpty() || linea.startsWith("#")) {
                    continue;
                }

                String[] partes = linea.split("\\|", 4);
                if (partes.length < 4) {
                    log.warn("{} línea {}: faltan datos, se salta.", ARCHIVO, numero);
                    continue;
                }

                Categoria categoria = categorias.get(partes[0].trim());
                if (categoria == null) {
                    log.warn("{} línea {}: la categoría \"{}\" no existe, se salta.", ARCHIVO, numero, partes[0]);
                    continue;
                }

                productos.add(new Producto(partes[1].trim(), partes[3].trim(), partes[2].trim(), categoria));
            }
        }
        return productos;
    }
}
