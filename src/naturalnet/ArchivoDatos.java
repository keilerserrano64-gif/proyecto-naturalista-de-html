package naturalnet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Un archivo de texto donde cada línea es un registro (un mensaje, una opinión...).
 * Los métodos son synchronized para que dos personas que envían a la vez
 * no mezclen sus líneas.
 */
final class ArchivoDatos {

    private final Path archivo;

    ArchivoDatos(Path archivo) {
        this.archivo = archivo;
    }

    synchronized void agregarLinea(String linea) throws IOException {
        Files.createDirectories(archivo.getParent());
        Files.writeString(archivo, linea + System.lineSeparator(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** Devuelve las líneas con datos (sin vacías ni comentarios que empiezan con #). */
    synchronized List<String> leerLineas() throws IOException {
        List<String> lineas = new ArrayList<>();
        if (!Files.exists(archivo)) {
            return lineas;
        }
        for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
            if (!linea.isBlank() && !linea.startsWith("#")) {
                lineas.add(linea);
            }
        }
        return lineas;
    }
}
