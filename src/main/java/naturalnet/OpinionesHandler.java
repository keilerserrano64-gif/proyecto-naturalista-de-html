package naturalnet;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Página "Tu perfil / Da tu opinión". Muestra las opiniones guardadas con su promedio
 * de estrellas y recibe opiniones nuevas desde el formulario.
 */
final class OpinionesHandler implements HttpHandler {

    private final Path plantilla;
    private final BaseDatos baseDatos;

    OpinionesHandler(Path raiz, BaseDatos baseDatos) {
        this.plantilla = raiz.resolve("views/da-tu-opinion.html");
        this.baseDatos = baseDatos;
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
        boolean gracias = Web.leerConsulta(intercambio).containsKey("gracias");
        String aviso = gracias ? "<div class=\"aviso exito\">¡Gracias por tu opinión! Ya aparece en la lista.</div>" : "";
        responder(intercambio, 200, aviso, new Opinion(null, "", 0, ""));
    }

    private void recibir(HttpExchange intercambio) throws IOException {
        Map<String, String> formulario = Web.leerFormulario(intercambio);
        Opinion opinion = Opinion.desdeFormulario(
                formulario.get("nombre"), formulario.get("estrellas"), formulario.get("comentario"));

        List<String> errores = opinion.validar();
        if (!errores.isEmpty()) {
            responder(intercambio, 400, ContactoHandler.listaDeErrores(errores), opinion);
            return;
        }

        baseDatos.guardarOpinion(opinion);
        Web.redirigir(intercambio, "da-tu-opinion.html?gracias=1#opiniones");
    }

    private void responder(HttpExchange intercambio, int codigo, String aviso, Opinion borrador) throws IOException {
        List<Opinion> lista = baseDatos.cargarOpiniones();

        Map<String, String> valores = new HashMap<>();
        valores.put("AVISO", aviso);
        valores.put("NOMBRE", Web.atributoValue(borrador.getNombre()));
        valores.put("COMENTARIO", Web.escapar(borrador.getComentario()));
        for (int i = 1; i <= 5; i++) {
            valores.put("MARCADA_" + i, borrador.getEstrellas() == i ? "checked" : "");
        }
        valores.put("RESUMEN_OPINIONES", resumen(lista));
        valores.put("LISTA_OPINIONES", listaHtml(lista));

        Web.enviarHtml(intercambio, codigo, Web.plantilla(plantilla, valores));
    }

    private static String resumen(List<Opinion> lista) {
        if (lista.isEmpty()) {
            return "Todavía no hay opiniones. ¡Sé el primero en opinar!";
        }
        int suma = 0;
        for (Opinion opinion : lista) {
            suma += opinion.getEstrellas();
        }
        double promedio = (double) suma / lista.size();
        String texto = String.format(Locale.US, "%.1f", promedio);
        return "<span class=\"estrellas\">" + Opinion.dibujarEstrellas((int) Math.round(promedio)) + "</span> "
                + texto + " de 5 · " + lista.size() + (lista.size() == 1 ? " opinión" : " opiniones");
    }

    private static String listaHtml(List<Opinion> lista) {
        StringBuilder html = new StringBuilder();
        for (Opinion opinion : lista) {
            html.append(opinion.comoHtml());
        }
        return html.toString();
    }
}
