package naturalnet;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Todos los productos de la tienda. Se cargan desde data/productos.txt,
 * donde cada línea es:  categoria|nombre|imagen|descripcion
 */
final class Catalogo {

    private final List<Producto> productos = new ArrayList<>();

    Catalogo(Path archivo) throws IOException {
        int numeroLinea = 0;
        for (String linea : new ArchivoDatos(archivo).leerLineas()) {
            numeroLinea++;
            String[] partes = linea.split("\\|", 4);
            Categoria categoria = partes.length == 4 ? Categoria.desdeClave(partes[0].trim()) : null;
            if (categoria == null) {
                System.err.println("Producto ignorado (línea de datos " + numeroLinea + "): " + linea);
                continue;
            }
            productos.add(new Producto(categoria, partes[1].trim(), partes[2].trim(), partes[3].trim()));
        }
    }

    int cantidad() {
        return productos.size();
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
