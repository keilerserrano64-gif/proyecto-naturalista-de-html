package naturalnet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Lector de los archivos de texto utilizados en la importación inicial. */
final class ArchivoDatos {

    private final Path archivo;

    ArchivoDatos(Path archivo) {
        this.archivo = archivo;
    }

    /** Devuelve las líneas con datos (sin vacías ni comentarios que empiezan con #). */
    List<String> leerLineas() throws IOException {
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
