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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Llena la base de datos la primera vez que arranca el proyecto.
 *
 * Si la tabla producto está vacía, crea las 3 categorías y guarda los productos
 * de datos/productos.txt. Así nadie tiene que llenar la base a mano.
 *
 * Si ya hay productos pero alguno tiene precio 0 (una base creada antes de que existieran
 * las ventas: MySQL le puso 0 a la columna nueva), le pone el precio de productos.txt
 * y unas existencias iniciales.
 */
@Component
public class CargaInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    private static final String ARCHIVO = "datos/productos.txt";

    /** Unidades con las que empieza cada producto. */
    static final int EXISTENCIAS_INICIALES = 25;

    /** Precio para un producto que no está en productos.txt (lo agregó alguien a mano). */
    static final int PRECIO_SI_NO_ESTA = 20000;

    /** Una línea de productos.txt. */
    record LineaProducto(String categoria, String nombre, String imagen, int precio, String descripcion) {
    }

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CargaInicial(CategoriaRepository categoriaRepository, ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Override
    @Transactional
    public void run(String... args) throws IOException {
        List<LineaProducto> lineas = leerArchivo();
        if (productoRepository.count() > 0) {
            completarPrecios(lineas);
            return;
        }

        Map<String, Categoria> categorias = crearCategorias();
        List<Producto> productos = new ArrayList<>();
        for (LineaProducto linea : lineas) {
            Categoria categoria = categorias.get(linea.categoria());
            if (categoria == null) {
                log.warn("{}: la categoría \"{}\" no existe, se salta {}.", ARCHIVO, linea.categoria(), linea.nombre());
                continue;
            }
            productos.add(new Producto(linea.nombre(), linea.descripcion(), linea.imagen(), categoria,
                    linea.precio(), EXISTENCIAS_INICIALES));
        }
        productoRepository.saveAll(productos);

        log.info("Carga inicial: {} categorías y {} productos guardados en la base de datos.",
                categorias.size(), productos.size());
    }

    /**
     * Productos que quedaron con precio 0: se busca su precio en productos.txt (por nombre o, si no, por imagen)
     * y se les ponen existencias iniciales. Los demás no se tocan.
     */
    private void completarPrecios(List<LineaProducto> lineas) {
        Map<String, Integer> porImagen = new HashMap<>();
        Map<String, Integer> porNombre = new HashMap<>();
        for (LineaProducto linea : lineas) {
            porImagen.put(linea.imagen(), linea.precio());
            porNombre.put(linea.nombre(), linea.precio());
        }

        int completados = 0;
        for (Producto producto : productoRepository.findAll()) {
            if (producto.getPrecio() > 0) {
                continue;
            }
            Integer precio = porNombre.getOrDefault(producto.getNombre(), porImagen.get(producto.getImagen()));
            producto.setPrecio(precio != null ? precio : PRECIO_SI_NO_ESTA);
            if (producto.getExistencias() == 0) {
                producto.setExistencias(EXISTENCIAS_INICIALES);
            }
            completados++;
        }
        if (completados > 0) {
            log.info("Se pusieron precio y existencias a {} productos que no tenían.", completados);
        }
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
     * Lee productos.txt línea por línea. Cada línea es: categoria|nombre|imagen|precio|descripcion
     * Las líneas vacías y las que empiezan con # se saltan.
     */
    private List<LineaProducto> leerArchivo() throws IOException {
        List<LineaProducto> lineas = new ArrayList<>();
        ClassPathResource archivo = new ClassPathResource(ARCHIVO);

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {
            String linea;
            int numero = 0;
            while ((linea = lector.readLine()) != null) {
                numero++;
                linea = linea.replace("\uFEFF", "").trim();
                if (linea.isEmpty() || linea.startsWith("#")) {
                    continue;
                }

                String[] partes = linea.split("\\|", 5);
                if (partes.length < 5) {
                    log.warn("{} línea {}: faltan datos, se salta.", ARCHIVO, numero);
                    continue;
                }
                int precio;
                try {
                    precio = Integer.parseInt(partes[3].trim());
                } catch (NumberFormatException e) {
                    log.warn("{} línea {}: el precio \"{}\" no es un número, se salta.", ARCHIVO, numero, partes[3]);
                    continue;
                }
                lineas.add(new LineaProducto(partes[0].trim(), partes[1].trim(), partes[2].trim(),
                        precio, partes[4].trim()));
            }
        }
        return lineas;
    }
}
