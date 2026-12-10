package naturalnet;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Funciones de ayuda que usan todos los handlers: leer formularios,
 * rellenar plantillas HTML, escapar texto y enviar respuestas.
 */
final class Web {

    /** Tamaño máximo aceptado para un formulario (10 KB). */
    private static final int LIMITE_FORMULARIO = 10_000;

    private Web() {
    }

    /** Lee los datos enviados por un formulario con method="post". */
    static Map<String, String> leerFormulario(HttpExchange intercambio) throws IOException {
        byte[] datos = intercambio.getRequestBody().readNBytes(LIMITE_FORMULARIO + 1);
        if (datos.length > LIMITE_FORMULARIO) {
            throw new IOException("Formulario demasiado grande");
        }
        return separarParametros(new String(datos, StandardCharsets.UTF_8));
    }

    /** Lee los parámetros de la URL, por ejemplo ?buscar=miel&categoria=tes */
    static Map<String, String> leerConsulta(HttpExchange intercambio) {
        return separarParametros(intercambio.getRequestURI().getRawQuery());
    }

    private static Map<String, String> separarParametros(String texto) {
        Map<String, String> parametros = new HashMap<>();
        if (texto == null || texto.isEmpty()) {
            return parametros;
        }
        for (String par : texto.split("&")) {
            int igual = par.indexOf('=');
            String clave = igual < 0 ? par : par.substring(0, igual);
            String valor = igual < 0 ? "" : par.substring(igual + 1);
            try {
                parametros.put(URLDecoder.decode(clave, StandardCharsets.UTF_8),
                        URLDecoder.decode(valor, StandardCharsets.UTF_8));
            } catch (IllegalArgumentException e) {
                // Parámetro mal formado: se ignora.
            }
        }
        return parametros;
    }

    /**
     * Convierte texto escrito por el usuario en texto seguro para meter dentro del HTML.
     * Así nadie puede inyectar etiquetas o scripts en la página.
     */
    static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(texto.length());
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                case '{' -> sb.append("&#123;"); // evita que alguien escriba {{MARCADORES}}
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Quita saltos de línea y el separador | para poder guardar el texto en una sola línea. */
    static String paraGuardar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace('|', '/').replaceAll("[\\r\\n\\t]+", " ").trim();
    }

    /** "Té de Menta" -> "te de menta". Sirve para buscar sin importar tildes ni mayúsculas. */
    static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    /**
     * Lee un archivo HTML y pone los datos de Java en los lugares marcados.
     * Las marcas están pensadas para que la página se vea bien aunque se abra sin el servidor:
     *
     *  - Bloque:   <!--{{CLAVE}}--> texto por defecto <!--{{/CLAVE}}-->
     *              Todo el bloque se cambia por el valor.
     *  - Textarea: <textarea ... data-java="CLAVE"></textarea>
     *              El valor se escribe dentro del textarea.
     *  - Atributo: <input ... data-java="CLAVE">
     *              data-java="CLAVE" se cambia por el valor (por ejemplo value="..." o checked).
     */
    static String plantilla(Path archivo, Map<String, String> valores) throws IOException {
        String html = Files.readString(archivo, StandardCharsets.UTF_8);
        for (Map.Entry<String, String> entrada : valores.entrySet()) {
            String clave = Pattern.quote(entrada.getKey());
            String valor = entrada.getValue();
            html = html.replaceAll("(?s)<!--\\{\\{" + clave + "\\}\\}-->.*?<!--\\{\\{/" + clave + "\\}\\}-->",
                    Matcher.quoteReplacement(valor));
            html = html.replace("data-java=\"" + entrada.getKey() + "\"></textarea>", ">" + valor + "</textarea>");
            html = html.replace("data-java=\"" + entrada.getKey() + "\"", valor);
        }
        return html;
    }

    /** Atributo value="..." seguro para un input. */
    static String atributoValue(String texto) {
        return "value=\"" + escapar(texto) + "\"";
    }

    static void enviarHtml(HttpExchange intercambio, int codigo, String html) throws IOException {
        enviar(intercambio, codigo, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8));
    }

    static void enviar(HttpExchange intercambio, int codigo, String tipo, byte[] cuerpo) throws IOException {
        intercambio.getResponseHeaders().set("Content-Type", tipo);
        boolean esHead = "HEAD".equals(intercambio.getRequestMethod());
        intercambio.sendResponseHeaders(codigo, esHead ? -1 : cuerpo.length);
        try (OutputStream salida = intercambio.getResponseBody()) {
            if (!esHead) {
                salida.write(cuerpo);
            }
        }
    }

    /** Después de guardar un formulario se redirige, así al recargar no se envía dos veces. */
    static void redirigir(HttpExchange intercambio, String destino) throws IOException {
        intercambio.getResponseHeaders().set("Location", destino);
        intercambio.sendResponseHeaders(303, -1);
        intercambio.close();
    }

    static void metodoNoPermitido(HttpExchange intercambio) throws IOException {
        enviarHtml(intercambio, 405, "<h1>405 - Método no permitido</h1>");
    }

    /** Envuelve un handler para que un error no tumbe la página: muestra un 500 y lo registra. */
    static HttpHandler conManejoDeErrores(HttpHandler handler) {
        return intercambio -> {
            try {
                handler.handle(intercambio);
            } catch (Exception e) {
                System.err.println("Error en " + intercambio.getRequestURI() + ": " + e.getMessage());
                try {
                    enviarHtml(intercambio, 500,
                            "<h1>500 - Ocurrió un error</h1><p>Intenta de nuevo.</p>"
                                    + "<p><a href=\"/index.html\">Volver al inicio</a></p>");
                } catch (IOException | RuntimeException ignorado) {
                    // La respuesta ya había empezado; no se puede hacer más.
                }
            } finally {
                intercambio.close();
            }
        };
    }
}
