package naturalnet;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpsExchange;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Inicio de sesión local para el panel de administración. */
final class AccesoAdmin {

    private static final String COOKIE = "naturalnet_admin";
    private static final Duration DURACION = Duration.ofMinutes(30);
    private static final Duration VENTANA_INTENTOS = Duration.ofMinutes(1);
    private static final int MAX_INTENTOS = 5;
    private static final SecureRandom AZAR = new SecureRandom();

    private final Path plantilla;
    private final byte[] clave;
    private final String correo;
    private final Path configuracion;
    private final ThreadPoolExecutor notificaciones = new ThreadPoolExecutor(
            1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(8),
            tarea -> {
                Thread hilo = new Thread(tarea, "naturalnet-notificaciones-admin");
                hilo.setDaemon(true);
                return hilo;
            },
            (tarea, ejecutor) -> System.err.println("Cola de notificaciones de Admin llena."));
    private final Map<String, Sesion> sesiones = new HashMap<>();
    private Instant finVentana = Instant.EPOCH;
    private int intentosFallidos;

    AccesoAdmin(Path raiz) throws IOException {
        plantilla = raiz.resolve("views/admin-acceso.html");
        clave = cargarSecreto(raiz.resolve("data/admin.clave"));
        configuracion = raiz.resolve("local.properties");
        correo = leerConfiguracion().getProperty("admin.correo", "").strip().toLowerCase(Locale.ROOT);
    }

    private Properties leerConfiguracion() throws IOException {
        Properties config = new Properties();
        if (Files.isRegularFile(configuracion)) {
            try (Reader entrada = Files.newBufferedReader(configuracion)) {
                config.load(entrada);
            }
        }
        return config;
    }

    private static byte[] cargarSecreto(Path archivo) throws IOException {
        if (!Files.exists(archivo)) {
            try {
                if (Files.getFileStore(archivo.getParent()).supportsFileAttributeView("posix")) {
                    Files.createFile(archivo, PosixFilePermissions.asFileAttribute(
                            PosixFilePermissions.fromString("rw-------")));
                    Files.writeString(archivo, secreto() + "\n", StandardOpenOption.WRITE);
                } else {
                    Files.writeString(archivo, secreto() + "\n", StandardOpenOption.CREATE_NEW);
                }
            } catch (FileAlreadyExistsException e) {
                // Otro arranque pudo haber generado la clave.
            }
        }
        String valor = Files.readString(archivo).strip();
        if (valor.length() < 16) {
            throw new IOException("El secreto de Admin en " + archivo.getFileName() + " debe tener al menos 16 caracteres.");
        }
        return valor.getBytes(StandardCharsets.UTF_8);
    }

    void entrar(HttpExchange intercambio) throws IOException {
        if (!intercambio.getRequestMethod().equals("POST")) {
            Web.metodoNoPermitido(intercambio);
            return;
        }

        if (!CorreoAdmin.direccionValida(correo)) {
            mostrar(intercambio, 503, "Falta configurar el correo de Admin.");
            return;
        }

        Map<String, String> formulario = Web.leerFormulario(intercambio);
        int estado = autenticar(formulario.getOrDefault("correo", ""), formulario.getOrDefault("clave", ""));
        if (estado != 200) {
            mostrar(intercambio, estado, estado == 429
                    ? "Demasiados intentos. Espera un minuto y vuelve a intentarlo."
                    : "El correo o la clave son incorrectos.");
            return;
        }
        iniciarSesion(intercambio);
        Instant ingreso = Instant.now();
        notificaciones.execute(() -> notificarIngreso(ingreso));
    }

    private void notificarIngreso(Instant ingreso) {
        try {
            Properties config = leerConfiguracion();
            String destinatario = config.getProperty("admin.notificacion.correo", "keilerserrano64@gmail.com").strip();
            CorreoAdmin envio = new CorreoAdmin(config, correo);
            if (envio.configurado() && CorreoAdmin.direccionValida(destinatario)) {
                envio.notificarIngreso(destinatario, correo, ingreso);
            } else {
                System.err.println("Aviso de ingreso de Admin pendiente de configurar en local.properties.");
            }
        } catch (IOException e) {
            System.err.println("No se pudo notificar el ingreso a Admin: " + e.getClass().getSimpleName());
        }
    }

    private synchronized int autenticar(String recibida, String claveRecibida) {
        Instant ahora = Instant.now();
        if (!ahora.isBefore(finVentana)) {
            finVentana = ahora.plus(VENTANA_INTENTOS);
            intentosFallidos = 0;
        }
        if (intentosFallidos >= MAX_INTENTOS) {
            return 429;
        }
        boolean claveValida = MessageDigest.isEqual(clave, claveRecibida.getBytes(StandardCharsets.UTF_8));
        if (!correo.equalsIgnoreCase(recibida.strip()) || !claveValida) {
            intentosFallidos++;
            return 401;
        }
        intentosFallidos = 0;
        return 200;
    }

    private synchronized void iniciarSesion(HttpExchange intercambio) throws IOException {
        Instant ahora = Instant.now();
        limpiar(ahora);
        String id = secreto();
        sesiones.put(id, new Sesion(id, secreto(), ahora.plus(DURACION)));
        ponerCookie(intercambio, COOKIE, id, DURACION.toSeconds());
        Web.redirigir(intercambio, "/admin");
    }

    synchronized Sesion sesion(HttpExchange intercambio) {
        limpiar(Instant.now());
        return sesiones.get(cookie(intercambio, COOKIE));
    }

    private static String cookie(HttpExchange intercambio, String nombre) {
        String prefijo = nombre + "=";
        for (String encabezado : intercambio.getRequestHeaders().getOrDefault("Cookie", List.of())) {
            for (String campo : encabezado.split(";")) {
                String cookie = campo.strip();
                if (cookie.startsWith(prefijo)) {
                    return cookie.substring(prefijo.length());
                }
            }
        }
        return "";
    }

    synchronized void salir(HttpExchange intercambio, Sesion sesion) throws IOException {
        sesiones.remove(sesion.id());
        ponerCookie(intercambio, COOKIE, "", 0);
        Web.redirigir(intercambio, "/admin");
    }

    private void limpiar(Instant ahora) {
        sesiones.values().removeIf(sesion -> !ahora.isBefore(sesion.vence()));
    }

    void mostrar(HttpExchange intercambio, int estado, String aviso) throws IOException {
        String html = aviso.isEmpty() ? "" : "<p class=\"aviso error\" role=\"alert\">" + Web.escapar(aviso) + "</p>";
        Web.enviarHtml(intercambio, estado, Web.plantilla(plantilla, Map.of("AVISO", html)));
    }

    private static void ponerCookie(HttpExchange intercambio, String nombre, String valor, long segundos) {
        intercambio.getResponseHeaders().add("Set-Cookie", nombre + "=" + valor
                + "; Path=/admin; HttpOnly; SameSite=Strict; Max-Age=" + segundos
                + (intercambio instanceof HttpsExchange ? "; Secure" : ""));
    }

    private static String secreto() {
        byte[] bytes = new byte[32];
        AZAR.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    record Sesion(String id, String token, Instant vence) {
    }

}
