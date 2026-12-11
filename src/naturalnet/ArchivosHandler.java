package naturalnet;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

/**
 * Entrega los archivos "normales" del sitio: páginas HTML, hojas de estilo e imágenes.
 * Solo deja leer archivos dentro de la carpeta del proyecto (y nunca la carpeta src ni data).
 */
final class ArchivosHandler implements HttpHandler {

    private static final Map<String, String> TIPOS = Map.of(
            "html", "text/html; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "gif", "image/gif",
            "svg", "image/svg+xml",
            "ico", "image/x-icon",
            "webp", "image/webp",
            "js", "text/javascript; charset=utf-8");

    private final Path raiz;

    ArchivosHandler(Path raiz) {
        this.raiz = raiz.normalize();
    }

    @Override
    public void handle(HttpExchange intercambio) throws IOException {
        String metodo = intercambio.getRequestMethod();
        if (!metodo.equals("GET") && !metodo.equals("HEAD")) {
            Web.metodoNoPermitido(intercambio);
            return;
        }

        String ruta = intercambio.getRequestURI().getPath();
        if (ruta.equals("/")) {
            ruta = "/index.html";
        }

        Path archivo = raiz.resolve(ruta.substring(1)).normalize();
        if (archivo.equals(raiz.resolve("views/admin.html"))
                || archivo.equals(raiz.resolve("views/admin-acceso.html"))) {
            Web.redirigir(intercambio, "/admin");
            return;
        }
        String extension = extension(archivo);
        boolean dentroDelProyecto = archivo.startsWith(raiz)
                && !archivo.startsWith(raiz.resolve("src"))
                && !archivo.startsWith(raiz.resolve("data"));

        if (!dentroDelProyecto || !Files.isRegularFile(archivo) || !TIPOS.containsKey(extension)) {
            Web.enviarHtml(intercambio, 404,
                    "<h1>404 - Página no encontrada</h1><p><a href=\"/index.html\">Volver al inicio</a></p>");
            return;
        }

        Web.enviar(intercambio, 200, TIPOS.get(extension), Files.readAllBytes(archivo));
    }

    private static String extension(Path archivo) {
        String nombre = archivo.getFileName() == null ? "" : archivo.getFileName().toString();
        int punto = nombre.lastIndexOf('.');
        return punto < 0 ? "" : nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
    }
}
