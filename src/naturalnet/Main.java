package naturalnet;

import com.sun.net.httpserver.HttpServer;

import java.awt.Desktop;
import java.io.IOException;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

/**
 * Punto de entrada de Naturalnet.
 *
 * Levanta un servidor web con com.sun.net.httpserver y almacena los datos en H2.
 * El servidor:
 *  - entrega las páginas HTML, el CSS y las imágenes (ArchivosHandler)
 *  - genera el catálogo con buscador y filtro por categoría (ProductosHandler)
 *  - recibe y guarda los mensajes del formulario de soporte (ContactoHandler)
 *  - recibe, guarda y muestra las opiniones de los usuarios (OpinionesHandler)
 *
 * Se debe ejecutar desde la carpeta raíz del proyecto (donde está index.html).
 */
public class Main {

    private static final int PUERTO = 8081;

    public static void main(String[] args) throws IOException {
        Path raiz = Path.of("").toAbsolutePath();
        if (!Files.exists(raiz.resolve("index.html"))) {
            System.err.println("No encuentro index.html en " + raiz);
            System.err.println("Ejecuta el programa desde la carpeta raíz del proyecto.");
            return;
        }

        BaseDatos baseDatos = new BaseDatos(raiz.resolve("data"));
        BaseMySql mysql = new BaseMySql(raiz);

        HttpServer servidor;
        try {
            servidor = HttpServer.create(new InetSocketAddress("localhost", PUERTO), 0);
        } catch (BindException e) {
            System.err.println("El puerto " + PUERTO + " ya está en uso. ¿Ya tienes el servidor abierto?");
            return;
        }

        try {
            mysql.migrarMensajes();
        } catch (SQLException e) {
            System.err.println("No se pudo migrar el historial de soporte a MySQL: " + e.getSQLState());
        }

        // Las rutas más específicas ganan sobre "/" (que entrega los archivos normales).
        servidor.createContext("/", Web.conManejoDeErrores(new ArchivosHandler(raiz)));
        servidor.createContext("/views/productos.html",
                Web.conManejoDeErrores(new ProductosHandler(raiz, baseDatos, mysql)));
        servidor.createContext("/views/contacto.html",
                Web.conManejoDeErrores(new ContactoHandler(raiz, mysql)));
        servidor.createContext("/views/da-tu-opinion.html",
                Web.conManejoDeErrores(new OpinionesHandler(raiz, baseDatos)));

        servidor.createContext("/admin", Web.conManejoDeErrores(new AdminHandler(raiz, mysql, baseDatos)));

        servidor.start();
        System.out.println("Naturalnet está funcionando.");
        URI direccion = URI.create("http://localhost:" + PUERTO);
        System.out.println("Abre en tu navegador: " + direccion);
        System.out.println("(Para detenerlo cierra esta ventana o presiona Ctrl+C)");

        if (args.length == 1 && args[0].equals("--abrir") && Desktop.isDesktopSupported()) {
            try {
                Desktop escritorio = Desktop.getDesktop();
                if (escritorio.isSupported(Desktop.Action.BROWSE)) {
                    escritorio.browse(direccion);
                }
            } catch (IOException e) {
                System.err.println("Abre Naturalnet manualmente en " + direccion);
            }
        }
    }
}
