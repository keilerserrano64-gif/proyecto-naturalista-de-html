package naturalnet;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Una opinión de un usuario: nombre, de 1 a 5 estrellas y un comentario. */
final class Opinion {

    private static final DateTimeFormatter FORMATO_VISIBLE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LocalDate fecha;
    private final String nombre;
    private final int estrellas;
    private final String comentario;

    Opinion(LocalDate fecha, String nombre, int estrellas, String comentario) {
        this.fecha = fecha;
        this.nombre = nombre == null ? "" : nombre.trim();
        this.estrellas = estrellas;
        this.comentario = comentario == null ? "" : comentario.trim();
    }

    /** Crea una opinión a partir del formulario. Las estrellas llegan como texto ("4"). */
    static Opinion desdeFormulario(String nombre, String estrellasTexto, String comentario) {
        int estrellas;
        try {
            estrellas = Integer.parseInt(estrellasTexto == null ? "" : estrellasTexto.trim());
        } catch (NumberFormatException e) {
            estrellas = 0; // validar() lo marcará como error
        }
        return new Opinion(LocalDate.now(), nombre, estrellas, comentario);
    }

    /** Lee una línea de data/opiniones.txt:  fecha|nombre|estrellas|comentario */
    static Opinion desdeLinea(String linea) {
        String[] partes = linea.split("\\|", 4);
        if (partes.length != 4) {
            return null;
        }
        try {
            return new Opinion(LocalDate.parse(partes[0]), partes[1], Integer.parseInt(partes[2]), partes[3]);
        } catch (DateTimeParseException | NumberFormatException e) {
            return null;
        }
    }

    String comoLinea() {
        return fecha + "|" + Web.paraGuardar(nombre) + "|" + estrellas + "|" + Web.paraGuardar(comentario);
    }

    List<String> validar() {
        List<String> errores = new ArrayList<>();
        if (nombre.length() < 2 || nombre.length() > 40) {
            errores.add("El nombre debe tener entre 2 y 40 caracteres.");
        }
        if (estrellas < 1 || estrellas > 5) {
            errores.add("Elige una calificación de 1 a 5 estrellas.");
        }
        if (comentario.length() < 5 || comentario.length() > 300) {
            errores.add("El comentario debe tener entre 5 y 300 caracteres.");
        }
        return errores;
    }

    String getNombre() {
        return nombre;
    }

    String getComentario() {
        return comentario;
    }

    int getEstrellas() {
        return estrellas;
    }

    /** 4 -> "★★★★☆" */
    static String dibujarEstrellas(int cantidad) {
        int llenas = Math.max(0, Math.min(5, cantidad));
        return "★".repeat(llenas) + "☆".repeat(5 - llenas);
    }

    String comoHtml() {
        return "<article class=\"opinion\">"
                + "<div class=\"opinion-cabecera\"><strong>" + Web.escapar(nombre) + "</strong>"
                + "<span class=\"estrellas\" title=\"" + estrellas + " de 5\">" + dibujarEstrellas(estrellas) + "</span></div>"
                + "<p>" + Web.escapar(comentario) + "</p>"
                + "<small>" + fecha.format(FORMATO_VISIBLE) + "</small>"
                + "</article>\n";
    }
}
