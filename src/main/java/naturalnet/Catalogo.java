package naturalnet;

import java.util.ArrayList;
import java.util.List;

/** Catálogo de productos cargados desde la base de datos. */
final class Catalogo {

    private final List<Producto> productos;

    Catalogo(List<Producto> productos) {
        this.productos = List.copyOf(productos);
    }

    /**
     * Filtra los productos.
     *
     * @param texto     lo que la persona escribió en el buscador (puede estar vacío)
     * @param categoria la categoría elegida, o null para todas
     */
    List<Producto> buscar(String texto, Categoria categoria) {
        String buscado = Web.normalizar(texto);
        // Primero se busca en los nombres ("vitamina c" -> solo la Vitamina C).
        List<Producto> resultado = filtrar(buscado, categoria, false);
        // Si ningún nombre coincide, se busca también en las descripciones ("energia", "huesos"...).
        if (resultado.isEmpty()) {
            resultado = filtrar(buscado, categoria, true);
        }
        return resultado;
    }

    private List<Producto> filtrar(String buscado, Categoria categoria, boolean incluirDescripcion) {
        List<Producto> resultado = new ArrayList<>();
        for (Producto producto : productos) {
            boolean categoriaOk = categoria == null || producto.getCategoria() == categoria;
            if (categoriaOk && producto.coincideCon(buscado, incluirDescripcion)) {
                resultado.add(producto);
            }
        }
        return resultado;
    }
}
