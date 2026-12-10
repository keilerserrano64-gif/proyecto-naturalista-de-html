package naturalnet;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Punto de entrada de Naturalnet.
 *
 * Levanta un servidor web con la librería que ya trae Java (com.sun.net.httpserver),
 * así que no hace falta instalar nada más. El servidor:
 *  - entrega las páginas HTML, el CSS y las imágenes (ArchivosHandler)
 *  - genera el catálogo con buscador y filtro por categoría (ProductosHandler)
 *  - recibe y guarda los mensajes del formulario de soporte (ContactoHandler)
 *  - recibe, guarda y muestra las opiniones de los usuarios (OpinionesHandler)
 *
 * Se debe ejecutar desde la carpeta raíz del proyecto (donde está index.html).
 */
public class Main {

    private static final int PUERTO = 8080;

    public static void main(String[] args) throws IOException {
        Path raiz = Path.of("").toAbsolutePath();
        if (!Files.exists(raiz.resolve("index.html"))) {
            System.err.println("No encuentro index.html en " + raiz);
            System.err.println("Ejecuta el programa desde la carpeta raíz del proyecto.");
            return;
        }

        Catalogo catalogo = new Catalogo(raiz.resolve("data/productos.txt"));
        ArchivoDatos mensajes = new ArchivoDatos(raiz.resolve("data/mensajes.txt"));
        ArchivoDatos opiniones = new ArchivoDatos(raiz.resolve("data/opiniones.txt"));

        HttpServer servidor;
        try {
            servidor = HttpServer.create(new InetSocketAddress("localhost", PUERTO), 0);
        } catch (BindException e) {
            System.err.println("El puerto " + PUERTO + " ya está en uso. ¿Ya tienes el servidor abierto?");
            return;
        }

        // Las rutas más específicas ganan sobre "/" (que entrega los archivos normales).
        servidor.createContext("/", Web.conManejoDeErrores(new ArchivosHandler(raiz)));
        servidor.createContext("/views/productos.html",
                Web.conManejoDeErrores(new ProductosHandler(raiz, catalogo)));
        servidor.createContext("/views/contacto.html",
                Web.conManejoDeErrores(new ContactoHandler(raiz, mensajes)));
        servidor.createContext("/views/da-tu-opinion.html",
                Web.conManejoDeErrores(new OpinionesHandler(raiz, opiniones)));

        servidor.start();
        System.out.println("Naturalnet está funcionando.");
        System.out.println("Abre en tu navegador: http://localhost:" + PUERTO);
        System.out.println("Productos cargados: " + catalogo.cantidad());
        System.out.println("(Para detenerlo cierra esta ventana o presiona Ctrl+C)");
    }
}
