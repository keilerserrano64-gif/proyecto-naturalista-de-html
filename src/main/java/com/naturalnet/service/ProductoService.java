package com.naturalnet.service;

import com.naturalnet.model.Categoria;
import com.naturalnet.model.GrupoProductos;
import com.naturalnet.model.Producto;
import com.naturalnet.repository.CategoriaRepository;
import com.naturalnet.repository.ProductoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Lógica de los productos: buscador, filtro por categoría, destacados y administración.
 */
@Service
@Transactional(readOnly = true)
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public ProductoService(ProductoRepository productoRepository, CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    /**
     * Filtra los productos por categoría y por texto, sin importar tildes ni mayúsculas.
     * Primero busca en los nombres ("vitamina c" trae solo la Vitamina C); si ningún nombre
     * coincide, busca también en las descripciones ("energia", "huesos"...).
     *
     * @param buscar    lo que la persona escribió (puede ser null o vacío)
     * @param categoria la clave de la categoría ("tes"), o null/vacío para todas
     */
    public List<Producto> listar(String buscar, String categoria) {
        List<Producto> base = existeCategoria(categoria)
                ? new ArrayList<>(productoRepository.findByCategoriaClave(categoria))
                : new ArrayList<>(productoRepository.findAll());
        base.sort(Comparator.comparing(Producto::getId));

        String buscado = normalizar(buscar);
        if (buscado.isEmpty()) {
            return base;
        }
        List<Producto> resultado = filtrar(base, buscado, false);
        if (resultado.isEmpty()) {
            resultado = filtrar(base, buscado, true);
        }
        return resultado;
    }

    /** Agrupa los productos por categoría, en el orden de las categorías. Omite las que quedan vacías. */
    public List<GrupoProductos> agrupar(List<Producto> productos) {
        List<GrupoProductos> grupos = new ArrayList<>();
        for (Categoria categoria : categorias()) {
            List<Producto> deEsta = productos.stream()
                    .filter(p -> p.getCategoria().getId().equals(categoria.getId()))
                    .toList();
            if (!deEsta.isEmpty()) {
                grupos.add(new GrupoProductos(categoria, deEsta));
            }
        }
        return grupos;
    }

    /** Los primeros productos de cada categoría, para la página de inicio. */
    public List<GrupoProductos> destacados(int porCategoria) {
        List<GrupoProductos> grupos = new ArrayList<>();
        for (GrupoProductos grupo : agrupar(listar(null, null))) {
            List<Producto> primeros = grupo.getProductos().stream().limit(porCategoria).toList();
            grupos.add(new GrupoProductos(grupo.getCategoria(), primeros));
        }
        return grupos;
    }

    /** Texto que va arriba de los resultados: "Se encontraron 12 productos para «miel»." */
    public String resumen(int cantidad, String buscar, String categoria) {
        String texto = buscar == null ? "" : buscar.trim();
        Optional<Categoria> elegida = existeCategoria(categoria)
                ? categoriaRepository.findByClave(categoria)
                : Optional.empty();

        if (texto.isEmpty() && elegida.isEmpty()) {
            return "Mostrando los " + cantidad + " productos de la tienda.";
        }
        String resumen = cantidad == 1 ? "Se encontró 1 producto" : "Se encontraron " + cantidad + " productos";
        if (!texto.isEmpty()) {
            resumen += " para «" + texto + "»";
        }
        if (elegida.isPresent()) {
            resumen += " en " + elegida.get().getNombre();
        }
        return resumen + ".";
    }

    /** Todos los productos, ordenados por categoría, para la administración. */
    public List<Producto> todosPorCategoria() {
        return productoRepository.findAll(Sort.by("categoria.id", "id"));
    }

    /** Cuántos productos hay en la tienda (para el panel de administración). */
    public long cantidad() {
        return productoRepository.count();
    }

    public Optional<Producto> buscarPorId(Long id) {
        return productoRepository.findById(id);
    }

    public boolean existe(Long id) {
        return id != null && productoRepository.existsById(id);
    }

    @Transactional
    public Producto guardar(Producto producto) {
        return productoRepository.save(producto);
    }

    @Transactional
    public void borrar(Long id) {
        productoRepository.deleteById(id);
    }

    public List<Categoria> categorias() {
        return categoriaRepository.findAll(Sort.by("id"));
    }

    public Optional<Categoria> categoriaPorId(Long id) {
        return id == null ? Optional.empty() : categoriaRepository.findById(id);
    }

    /** true si la clave es de una categoría que existe ("tes"); false si es null, vacía o no existe. */
    public boolean existeCategoria(String clave) {
        return clave != null && !clave.isBlank() && categoriaRepository.findByClave(clave).isPresent();
    }

    // ---------- Búsqueda sin tildes (la misma lógica que tenía Catalogo.java) ----------

    private static List<Producto> filtrar(List<Producto> productos, String buscado, boolean incluirDescripcion) {
        List<Producto> resultado = new ArrayList<>();
        for (Producto producto : productos) {
            String dondeBuscar = incluirDescripcion
                    ? producto.getNombre() + " " + producto.getDescripcion()
                    : producto.getNombre();
            if (coincide(dondeBuscar, buscado)) {
                resultado.add(producto);
            }
        }
        return resultado;
    }

    /**
     * true si cada palabra buscada es el comienzo de alguna palabra del texto.
     * Así "te" encuentra "Té verde", pero no "contiene".
     */
    static boolean coincide(String texto, String buscadoNormalizado) {
        String[] palabrasTexto = normalizar(texto).split("[^a-z0-9]+");
        for (String buscada : buscadoNormalizado.split("[^a-z0-9]+")) {
            if (buscada.isEmpty()) {
                continue;
            }
            boolean encontrada = false;
            for (String palabra : palabrasTexto) {
                if (palabra.startsWith(buscada)) {
                    encontrada = true;
                    break;
                }
            }
            if (!encontrada) {
                return false;
            }
        }
        return true;
    }

    /** Quita tildes, pasa a minúsculas y quita espacios de los lados: " Té Verde " -> "te verde". */
    static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }
}
