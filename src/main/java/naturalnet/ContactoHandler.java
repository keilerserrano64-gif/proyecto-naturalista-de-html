package naturalnet;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Página de soporte. Con GET muestra el formulario; con POST lo valida y,
 * si está bien, lo guarda en la base de datos.
 */
final class ContactoHandler implements HttpHandler {

    private final Path plantilla;
    private final BaseMySql mensajes;

    ContactoHandler(Path raiz, BaseMySql mensajes) {
        this.plantilla = raiz.resolve("views/contacto.html");
        this.mensajes = mensajes;
    }

    @Override
    public void handle(HttpExchange intercambio) throws IOException {
        switch (intercambio.getRequestMethod()) {
            case "GET", "HEAD" -> mostrar(intercambio);
            case "POST" -> recibir(intercambio);
            default -> Web.metodoNoPermitido(intercambio);
        }
    }

    private void mostrar(HttpExchange intercambio) throws IOException {
        boolean enviado = Web.leerConsulta(intercambio).containsKey("enviado");
        String aviso = enviado
                ? "<div class=\"aviso exito\">¡Gracias! Recibimos tu mensaje y te responderemos pronto.</div>"
                : "";
        responder(intercambio, 200, aviso, new MensajeContacto("", "", ""));
    }

    private void recibir(HttpExchange intercambio) throws IOException {
        Map<String, String> formulario = Web.leerFormulario(intercambio);
        MensajeContacto mensaje = new MensajeContacto(
                formulario.get("nombre"), formulario.get("correo"), formulario.get("mensaje"));

        List<String> errores = mensaje.validar();
        if (!errores.isEmpty()) {
            // Se vuelve a mostrar el formulario con lo que la persona escribió y los errores.
            responder(intercambio, 400, listaDeErrores(errores), mensaje);
            return;
        }

        try {
            mensajes.guardar(mensaje);
        } catch (SQLException e) {
            System.err.println("No se pudo guardar el mensaje de soporte en MySQL: " + e.getSQLState());
            responder(intercambio, 503,
                    "<div class=\"aviso error\">No pudimos recibir tu mensaje. Inténtalo más tarde.</div>", mensaje);
            return;
        }
        Web.redirigir(intercambio, "contacto.html?enviado=1");
    }

    private void responder(HttpExchange intercambio, int codigo, String aviso, MensajeContacto datos)
            throws IOException {
        Map<String, String> valores = new HashMap<>();
        valores.put("AVISO", aviso);
        valores.put("FORMULARIO", "<form class=\"formulario\" action=\"contacto.html\" method=\"post\">");
        valores.put("NOMBRE", Web.atributoValue(datos.getNombre()));
        valores.put("CORREO", Web.atributoValue(datos.getCorreo()));
        valores.put("MENSAJE", Web.escapar(datos.getMensaje()));
        Web.enviarHtml(intercambio, codigo, Web.plantilla(plantilla, valores));
    }

    static String listaDeErrores(List<String> errores) {
        StringBuilder html = new StringBuilder("<div class=\"aviso error\"><strong>Revisa lo siguiente:</strong><ul>");
        for (String error : errores) {
            html.append("<li>").append(Web.escapar(error)).append("</li>");
        }
        return html.append("</ul></div>").toString();
    }
}
