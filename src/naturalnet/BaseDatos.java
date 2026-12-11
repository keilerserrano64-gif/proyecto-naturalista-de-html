package naturalnet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class BaseDatos {

    private static final String INSERTAR_MENSAJE =
            "INSERT INTO mensajes (fecha, nombre, correo, mensaje) VALUES (?, ?, ?, ?)";
    private static final String INSERTAR_OPINION =
            "INSERT INTO opiniones (fecha, nombre, estrellas, comentario) VALUES (?, ?, ?, ?)";

    private final String url;

    BaseDatos(Path carpeta) throws IOException {
        Files.createDirectories(carpeta);
        url = "jdbc:h2:file:" + carpeta.toAbsolutePath().resolve("naturalnet");
        try (Connection conexion = conectar(); Statement sql = conexion.createStatement()) {
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS productos (
                        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        categoria VARCHAR NOT NULL CHECK (categoria IN ('vitaminas', 'tes', 'mieles')),
                        nombre VARCHAR NOT NULL,
                        imagen VARCHAR NOT NULL,
                        descripcion VARCHAR NOT NULL
                    )
                    """);
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS mensajes (
                        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        fecha TIMESTAMP NOT NULL,
                        nombre VARCHAR NOT NULL,
                        correo VARCHAR NOT NULL,
                        mensaje VARCHAR NOT NULL
                    )
                    """);
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS opiniones (
                        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        fecha DATE NOT NULL,
                        nombre VARCHAR NOT NULL,
                        estrellas INT NOT NULL CHECK (estrellas BETWEEN 1 AND 5),
                        comentario VARCHAR NOT NULL
                    )
                    """);
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS movimientos_inventario (
                        operacion UUID PRIMARY KEY,
                        catalogo VARCHAR(5) NOT NULL,
                        producto_id BIGINT NOT NULL,
                        cantidad INT NOT NULL CHECK (cantidad <> 0),
                        fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            sql.executeUpdate("""
                    CREATE INDEX IF NOT EXISTS movimientos_producto
                    ON movimientos_inventario (catalogo, producto_id)
                    """);
            sql.executeUpdate("CREATE TABLE IF NOT EXISTS migraciones (version INT PRIMARY KEY)");
            conexion.setAutoCommit(false);

            // La marca y los registros se confirman juntos.
            try {
                sql.executeUpdate("INSERT INTO migraciones (version) VALUES (1)");
            } catch (SQLException e) {
                if ("23505".equals(e.getSQLState())) {
                    conexion.rollback();
                    return;
                }
                throw e;
            }

            try {
                importarArchivos(conexion, carpeta);
                conexion.commit();
            } catch (IOException | SQLException e) {
                conexion.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IOException("No se pudo inicializar la base de datos de Naturalnet.", e);
        }
    }

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }

    private static void importarArchivos(Connection conexion, Path carpeta) throws IOException, SQLException {
        try (PreparedStatement sql = conexion.prepareStatement(
                "INSERT INTO productos (categoria, nombre, imagen, descripcion) VALUES (?, ?, ?, ?)")) {
            for (String linea : new ArchivoDatos(carpeta.resolve("productos.txt")).leerLineas()) {
                String[] datos = linea.split("\\|", 4);
                if (datos.length != 4 || Categoria.desdeClave(datos[0].trim()) == null) {
                    System.err.println("Se omitió una línea inválida en productos.txt.");
                    continue;
                }
                insertar(sql, datos[0].trim(), datos[1].trim(), datos[2].trim(), datos[3].trim());
            }
        }

        try (PreparedStatement sql = conexion.prepareStatement(INSERTAR_MENSAJE)) {
            for (String linea : new ArchivoDatos(carpeta.resolve("mensajes.txt")).leerLineas()) {
                String[] datos = linea.split("\\|", 4);
                if (datos.length != 4) {
                    System.err.println("Se omitió una línea inválida en mensajes.txt.");
                    continue;
                }
                try {
                    LocalDateTime fecha = LocalDateTime.parse(datos[0].replace(' ', 'T'));
                    insertar(sql, fecha, datos[1], datos[2], datos[3]);
                } catch (DateTimeParseException e) {
                    System.err.println("Se omitió un mensaje con fecha inválida en mensajes.txt.");
                }
            }
        }

        try (PreparedStatement sql = conexion.prepareStatement(INSERTAR_OPINION)) {
            for (String linea : new ArchivoDatos(carpeta.resolve("opiniones.txt")).leerLineas()) {
                Opinion opinion = Opinion.desdeLinea(linea);
                if (opinion == null || opinion.getEstrellas() < 1 || opinion.getEstrellas() > 5) {
                    System.err.println("Se omitió una línea inválida en opiniones.txt.");
                    continue;
                }
                insertarOpinion(sql, opinion);
            }
        }
    }

    List<Producto> cargarProductos() throws IOException {
        List<Producto> productos = new ArrayList<>();
        try (Connection conexion = conectar(); Statement sql = conexion.createStatement();
             ResultSet filas = sql.executeQuery("SELECT id, categoria, nombre, imagen, descripcion FROM productos ORDER BY id")) {
            while (filas.next()) {
                productos.add(new Producto(filas.getLong("id"), Categoria.desdeClave(filas.getString("categoria")),
                        filas.getString("nombre"), filas.getString("imagen"), filas.getString("descripcion")));
            }
        } catch (SQLException e) {
            throw new IOException("No se pudieron leer los productos.", e);
        }
        return productos;
    }

    void guardarProducto(Producto producto) throws IOException {
        try (Connection conexion = conectar(); PreparedStatement sql = conexion.prepareStatement(
                "INSERT INTO productos (categoria, nombre, imagen, descripcion) VALUES (?, ?, ?, ?)")) {
            insertar(sql, producto.getCategoria().getClave(), producto.getNombre(), producto.getImagen(),
                    producto.getDescripcion());
        } catch (SQLException e) {
            throw new IOException("No se pudo guardar el producto.", e);
        }
    }

    Map<Long, InventarioProducto> cargarInventario(String catalogo) throws IOException {
        Map<Long, InventarioProducto> inventario = new HashMap<>();
        try (Connection conexion = conectar(); PreparedStatement consulta = conexion.prepareStatement("""
                SELECT producto_id, SUM(cantidad) AS stock,
                       SUM(CASE WHEN cantidad < 0 THEN 1 ELSE 0 END) AS ventas,
                       SUM(CASE WHEN cantidad < 0 THEN -cantidad ELSE 0 END) AS unidades_vendidas
                FROM movimientos_inventario
                WHERE catalogo = ?
                GROUP BY producto_id
                """)) {
            consulta.setString(1, catalogo);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    inventario.put(filas.getLong("producto_id"), new InventarioProducto(
                            filas.getLong("stock"), filas.getLong("ventas"), filas.getLong("unidades_vendidas")));
                }
            }
        } catch (SQLException e) {
            throw new IOException("No se pudo leer el inventario.", e);
        }
        return inventario;
    }

    // Solo una operación por vez puede comprobar y modificar el stock en este servidor.
    synchronized boolean registrarMovimiento(String catalogo, long producto, int cantidad, UUID operacion)
            throws IOException {
        try (Connection conexion = conectar();
             PreparedStatement existente = conexion.prepareStatement(
                     "SELECT 1 FROM movimientos_inventario WHERE operacion = ?");
             PreparedStatement stock = conexion.prepareStatement("""
                     SELECT COALESCE(SUM(cantidad), 0) FROM movimientos_inventario
                     WHERE catalogo = ? AND producto_id = ?
                     """);
             PreparedStatement insertar = conexion.prepareStatement("""
                     INSERT INTO movimientos_inventario (operacion, catalogo, producto_id, cantidad)
                     VALUES (?, ?, ?, ?)
                     """)) {
            conexion.setAutoCommit(false);
            existente.setObject(1, operacion);
            try (ResultSet fila = existente.executeQuery()) {
                if (fila.next()) {
                    conexion.rollback();
                    return true;
                }
            }
            if (cantidad < 0) {
                stock.setString(1, catalogo);
                stock.setLong(2, producto);
                try (ResultSet fila = stock.executeQuery()) {
                    fila.next();
                    if (fila.getLong(1) < -(long) cantidad) {
                        conexion.rollback();
                        return false;
                    }
                }
            }
            insertar.setObject(1, operacion);
            insertar.setString(2, catalogo);
            insertar.setLong(3, producto);
            insertar.setInt(4, cantidad);
            insertar.executeUpdate();
            conexion.commit();
            return true;
        } catch (SQLException e) {
            throw new IOException("No se pudo guardar el movimiento de inventario.", e);
        }
    }

    record InventarioProducto(long stock, long ventas, long unidadesVendidas) {
        static final InventarioProducto VACIO = new InventarioProducto(0, 0, 0);
    }

    List<Opinion> cargarOpiniones() throws IOException {
        List<Opinion> opiniones = new ArrayList<>();
        try (Connection conexion = conectar(); Statement sql = conexion.createStatement();
             ResultSet filas = sql.executeQuery("SELECT fecha, nombre, estrellas, comentario FROM opiniones ORDER BY id DESC")) {
            while (filas.next()) {
                opiniones.add(new Opinion(filas.getObject("fecha", LocalDate.class), filas.getString("nombre"),
                        filas.getInt("estrellas"), filas.getString("comentario")));
            }
        } catch (SQLException e) {
            throw new IOException("No se pudieron leer las opiniones.", e);
        }
        return opiniones;
    }

    void guardarOpinion(Opinion opinion) throws IOException {
        try (Connection conexion = conectar(); PreparedStatement sql = conexion.prepareStatement(INSERTAR_OPINION)) {
            insertarOpinion(sql, opinion);
        } catch (SQLException e) {
            throw new IOException("No se pudo guardar la opinión.", e);
        }
    }

    private static void insertarOpinion(PreparedStatement sql, Opinion opinion) throws SQLException {
        insertar(sql, opinion.getFecha(), opinion.getNombre(), opinion.getEstrellas(), opinion.getComentario());
    }

    private static void insertar(PreparedStatement sql, Object... valores) throws SQLException {
        for (int i = 0; i < valores.length; i++) {
            sql.setObject(i + 1, valores[i]);
        }
        sql.executeUpdate();
    }
}
