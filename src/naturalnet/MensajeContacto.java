package naturalnet;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Un mensaje enviado desde el formulario de soporte. */
final class MensajeContacto {

    private static final Pattern CORREO_VALIDO =
            Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[A-Za-z]{2,}$");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String nombre;
    private final String correo;
    private final String mensaje;

    MensajeContacto(String nombre, String correo, String mensaje) {
        this.nombre = nombre == null ? "" : nombre.trim();
        this.correo = correo == null ? "" : correo.trim();
        this.mensaje = mensaje == null ? "" : mensaje.trim();
    }

    String getNombre() {
        return nombre;
    }

    String getCorreo() {
        return correo;
    }

    String getMensaje() {
        return mensaje;
    }

    /** Revisa los datos. Si la lista sale vacía, el mensaje está bien. */
    List<String> validar() {
        List<String> errores = new ArrayList<>();
        if (nombre.length() < 3) {
            errores.add("El nombre debe tener al menos 3 letras.");
        } else if (nombre.length() > 60) {
            errores.add("El nombre no puede pasar de 60 caracteres.");
        }
        if (!CORREO_VALIDO.matcher(correo).matches() || correo.length() > 100) {
            errores.add("Escribe un correo válido, por ejemplo nombre@correo.com.");
        }
        if (mensaje.length() < 10) {
            errores.add("El mensaje debe tener al menos 10 caracteres.");
        } else if (mensaje.length() > 500) {
            errores.add("El mensaje no puede pasar de 500 caracteres.");
        }
        return errores;
    }

    /** Línea que se guarda en data/mensajes.txt:  fecha|nombre|correo|mensaje */
    String comoLinea() {
        return LocalDateTime.now().format(FORMATO_FECHA) + "|" + Web.paraGuardar(nombre) + "|"
                + Web.paraGuardar(correo) + "|" + Web.paraGuardar(mensaje);
    }
}
