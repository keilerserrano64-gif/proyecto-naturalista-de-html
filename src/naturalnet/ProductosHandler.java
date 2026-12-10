package naturalnet;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Página de productos con buscador y filtro por categoría.
 * Ejemplo: /views/productos.html?buscar=miel&categoria=mieles
 */
final class ProductosHandler implements HttpHandler {

    private final Path plantilla;
    private final Catalogo catalogo;

    ProductosHandler(Path raiz, Catalogo catalogo) {
        this.plantilla = raiz.resolve("views/productos.html");
        this.catalogo = catalogo;
    }

    @Override
    public void handle(HttpExchange intercambio) throws IOException {
        String metodo = intercambio.getRequestMethod();
        if (!metodo.equals("GET") && !metodo.equals("HEAD")) {
            Web.metodoNoPermitido(intercambio);
            return;
        }

        Map<String, String> consulta = Web.leerConsulta(intercambio);
        String buscar = consulta.getOrDefault("buscar", "").trim();
        Categoria categoria = Categoria.desdeClave(consulta.getOrDefault("categoria", ""));

        List<Producto> encontrados = catalogo.buscar(buscar, categoria);

        Map<String, String> valores = new HashMap<>();
        valores.put("BUSCAR", Web.atributoValue(buscar));
        valores.put("OPCIONES_CATEGORIA", opcionesCategoria(categoria));
        valores.put("RESUMEN", resumen(encontrados.size(), buscar, categoria));
        valores.put("PRODUCTOS", productosPorCategoria(encontrados));

        Web.enviarHtml(intercambio, 200, Web.plantilla(plantilla, valores));
    }

    private static String opcionesCategoria(Categoria elegida) {
        StringBuilder html = new StringBuilder();
        html.append("<option value=\"\">Todas las categorías</option>");
        for (Categoria categoria : Categoria.values()) {
            html.append("<option value=\"").append(categoria.getClave()).append('"')
                    .append(categoria == elegida ? " selected" : "")
                    .append('>').append(categoria.getTitulo()).append("</option>");
        }
        return html.toString();
    }

    private String resumen(int cantidad, String buscar, Categoria categoria) {
        if (buscar.isEmpty() && categoria == null) {
            return "Mostrando los " + catalogo.cantidad() + " productos de la tienda.";
        }
        String texto = cantidad == 1 ? "Se encontró 1 producto" : "Se encontraron " + cantidad + " productos";
        if (!buscar.isEmpty()) {
            texto += " para «" + Web.escapar(buscar) + "»";
        }
        if (categoria != null) {
            texto += " en " + categoria.getTitulo();
        }
        return texto + ". <a href=\"productos.html\">Ver todos</a>";
    }

    /** Arma una fila (como en la página original) por cada categoría que tenga resultados. */
    private static String productosPorCategoria(List<Producto> productos) {
        if (productos.isEmpty()) {
            return "    <p class=\"sin-resultados\">No encontramos productos con esa búsqueda. "
                    + "Prueba con otra palabra, por ejemplo «té» o «vitamina».</p>\n";
        }
        StringBuilder html = new StringBuilder();
        for (Categoria categoria : Categoria.values()) {
            StringBuilder tarjetas = new StringBuilder();
            int cuantos = 0;
            for (Producto producto : productos) {
                if (producto.getCategoria() == categoria) {
                    tarjetas.append(producto.comoHtml());
                    cuantos++;
                }
            }
            if (cuantos > 0) {
                html.append("    <h2>").append(categoria.getTitulo())
                        .append(" <span class=\"contador\">(").append(cuantos).append(")</span></h2>\n")
                        .append("    <div class=\"productos-grid\">\n")
                        .append(tarjetas)
                        .append("    </div>\n    <hr>\n");
            }
        }
        return html.toString();
    }
}
