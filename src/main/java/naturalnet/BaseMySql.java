package naturalnet;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Acceso al catálogo y a los mensajes de soporte en MySQL. */
final class BaseMySql {

    private static final String INSERTAR = """
            INSERT INTO mensaje_contacto (fecha, nombre, correo, mensaje) VALUES (?, ?, ?, ?)
            """;

    private final Path datosH2;
    private final Properties configuracion = new Properties();
    private boolean migracionRevisada;

    BaseMySql(Path raiz) throws IOException {
        datosH2 = raiz.resolve("data/naturalnet");
        Path archivo = raiz.resolve("local.properties");
        if (Files.exists(archivo)) {
            try (Reader entrada = Files.newBufferedReader(archivo)) {
                configuracion.load(entrada);
            }
        }
    }

    boolean configurado() {
        return configuracion.containsKey("spring.datasource.password");
    }

    boolean usaCatalogo() {
        return configurado() && Boolean.parseBoolean(configuracion.getProperty("naturalnet.catalogo.mysql", "true"));
    }

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(
                configuracion.getProperty("spring.datasource.url", "jdbc:mysql://localhost:3306/naturalnet"),
                configuracion.getProperty("spring.datasource.username", "root"),
                configuracion.getProperty("spring.datasource.password"));
    }

    synchronized void migrarMensajes() throws SQLException {
        if (migracionRevisada || !configurado()) {
            return;
        }

        if (Files.isRegularFile(datosH2.resolveSibling("naturalnet.mv.db"))) {
            try (Connection destino = conectar(); Statement sql = destino.createStatement()) {
                sql.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS naturalnet_migraciones (
                            clave VARCHAR(80) PRIMARY KEY
                        ) ENGINE=InnoDB
                        """);
                destino.setAutoCommit(false);
                try {
                    sql.executeUpdate("INSERT INTO naturalnet_migraciones VALUES ('mensajes-h2-v1')");
                } catch (SQLException e) {
                    destino.rollback();
                    if (e.getErrorCode() == 1062) {
                        migracionRevisada = true;
                        return;
                    }
                    throw e;
                }
                try {
                    copiarMensajes(destino);
                    destino.commit();
                } catch (SQLException e) {
                    destino.rollback();
                    throw e;
                }
            }
        }
        migracionRevisada = true;
    }

    private void copiarMensajes(Connection destino) throws SQLException {
        String urlH2 = "jdbc:h2:file:" + datosH2.toAbsolutePath() + ";IFEXISTS=TRUE;ACCESS_MODE_DATA=r";
        try (Connection origen = DriverManager.getConnection(urlH2, "sa", "");
             Statement consulta = origen.createStatement();
             ResultSet filas = consulta.executeQuery("SELECT fecha, nombre, correo, mensaje FROM mensajes ORDER BY id");
             PreparedStatement insertar = destino.prepareStatement(INSERTAR)) {
            while (filas.next()) {
                insertarMensaje(insertar, filas.getObject("fecha", LocalDateTime.class),
                        filas.getString("nombre"), filas.getString("correo"), filas.getString("mensaje"));
            }
        }
    }

    void guardar(MensajeContacto mensaje) throws SQLException {
        if (!configurado()) {
            throw new SQLException("Configura spring.datasource.password en local.properties para activar Soporte en MySQL.");
        }
        migrarMensajes();
        try (Connection conexion = conectar(); PreparedStatement sql = conexion.prepareStatement(INSERTAR)) {
            insertarMensaje(sql, LocalDateTime.now(), mensaje.getNombre(), mensaje.getCorreo(), mensaje.getMensaje());
        }
    }

    List<Producto> cargarProductos() throws SQLException {
        List<Producto> productos = new ArrayList<>();
        try (Connection conexion = conectar(); Statement sql = conexion.createStatement();
             ResultSet filas = sql.executeQuery("""
                     SELECT p.id, c.clave, p.nombre, p.imagen, p.descripcion
                     FROM producto p JOIN categoria c ON p.categoria_id = c.id ORDER BY p.id
                     """)) {
            while (filas.next()) {
                Categoria categoria = Categoria.desdeClave(filas.getString("clave"));
                if (categoria != null) {
                    productos.add(new Producto(filas.getLong("id"), categoria, filas.getString("nombre"),
                            filas.getString("imagen"), filas.getString("descripcion")));
                }
            }
        }
        return productos;
    }

    void guardarProducto(Producto producto) throws SQLException {
        try (Connection conexion = conectar(); PreparedStatement sql = conexion.prepareStatement("""
                INSERT INTO producto (nombre, descripcion, imagen, categoria_id)
                SELECT ?, ?, ?, id FROM categoria WHERE clave = ?
                """)) {
            sql.setString(1, producto.getNombre());
            sql.setString(2, producto.getDescripcion());
            sql.setString(3, producto.getImagen());
            sql.setString(4, producto.getCategoria().getClave());
            if (sql.executeUpdate() != 1) {
                throw new SQLException("No existe la categoría del producto en MySQL.");
            }
        }
    }

    List<MensajeRecibido> cargarMensajes() throws SQLException {
        List<MensajeRecibido> mensajes = new ArrayList<>();
        try (Connection conexion = conectar(); Statement sql = conexion.createStatement();
             ResultSet filas = sql.executeQuery("""
                     SELECT fecha, nombre, correo, mensaje, leido
                     FROM mensaje_contacto ORDER BY fecha DESC, id DESC
                     """)) {
            while (filas.next()) {
                mensajes.add(new MensajeRecibido(filas.getObject("fecha", LocalDateTime.class),
                        filas.getString("nombre"), filas.getString("correo"), filas.getString("mensaje"),
                        filas.getBoolean("leido")));
            }
        }
        return mensajes;
    }

    record MensajeRecibido(LocalDateTime fecha, String nombre, String correo, String texto, boolean leido) {
    }

    private static void insertarMensaje(PreparedStatement sql, LocalDateTime fecha,
                                        String nombre, String correo, String mensaje) throws SQLException {
        sql.setObject(1, fecha);
        sql.setString(2, nombre);
        sql.setString(3, correo);
        sql.setString(4, mensaje);
        sql.executeUpdate();
    }
}
