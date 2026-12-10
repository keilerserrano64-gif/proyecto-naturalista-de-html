package naturalnet;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpsExchange;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

final class AdminHandler implements HttpHandler {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final DateTimeFormatter RELOJ = DateTimeFormatter
            .ofLocalizedDateTime(FormatStyle.FULL, FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag("es-CO"));
    private static final String TIPOS_IMAGEN = "(?i)[a-z0-9][a-z0-9._-]{0,94}\\.(png|jpe?g|webp|gif)";

    private final Path plantilla;
    private final Path imagenes;
    private final BaseMySql mysql;
    private final BaseDatos baseDatos;
    private final AccesoAdmin acceso;

    AdminHandler(Path raiz, BaseMySql mysql, BaseDatos baseDatos) throws IOException {
        plantilla = raiz.resolve("views/admin.html");
        imagenes = raiz.resolve("img/productos");
        this.mysql = mysql;
        this.baseDatos = baseDatos;
        acceso = new AccesoAdmin(raiz);
    }

    @Override
    public void handle(HttpExchange intercambio) throws IOException {
        intercambio.getResponseHeaders().set("Cache-Control", "no-store");
        intercambio.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'self'; frame-ancestors 'none'; form-action 'self'; base-uri 'none'");
        intercambio.getResponseHeaders().set("Referrer-Policy", "same-origin");
        String host = intercambio.getRequestHeaders().getFirst("Host");
        if (host == null || !host.matches("(?i)(localhost|127\\.0\\.0\\.1|\\[::1\\])(:[0-9]+)?")) {
            Web.enviarHtml(intercambio, 403, "<h1>Acceso disponible desde localhost.</h1>");
            return;
        }

        String ruta = intercambio.getRequestURI().getPath();
        String metodo = intercambio.getRequestMethod();
        if (metodo.equals("POST")) {
            String origen = intercambio.getRequestHeaders().getFirst("Origin");
            String esquema = intercambio instanceof HttpsExchange ? "https://" : "http://";
            if (origen != null && !origen.equalsIgnoreCase(esquema + host)) {
                acceso.mostrar(intercambio, 403, "Vuelve a escribir el correo y la clave para iniciar sesión.");
                return;
            }
        }
        boolean lectura = metodo.equals("GET") || metodo.equals("HEAD");
        boolean inicio = ruta.equals("/admin") || ruta.equals("/admin/");
        if (ruta.equals("/admin/entrar")) {
            if (lectura) {
                Web.redirigir(intercambio, "/admin");
            } else {
                acceso.entrar(intercambio);
            }
            return;
        }

        AccesoAdmin.Sesion sesion = acceso.sesion(intercambio);
        if (sesion == null) {
            if (inicio && lectura) {
                acceso.mostrar(intercambio, 200, "");
            } else {
                Web.redirigir(intercambio, "/admin");
            }
            return;
        }

        if (ruta.equals("/admin/salir")) {
            if (!metodo.equals("POST")) {
                Web.metodoNoPermitido(intercambio);
            } else if (validarToken(intercambio, sesion, Web.leerFormulario(intercambio))) {
                acceso.salir(intercambio, sesion);
            }
            return;
        }

        if (inicio) {
            if (lectura) {
                Map<String, String> consulta = Web.leerConsulta(intercambio);
                String aviso = "";
                if (consulta.containsKey("guardado")) {
                    aviso = "<p class=\"aviso exito\" role=\"status\">Producto guardado.</p>";
                } else if (consulta.containsKey("movimiento")) {
                    aviso = "<p class=\"aviso exito\" role=\"status\">Movimiento registrado.</p>";
                }
                mostrar(intercambio, 200, aviso, Map.of(), sesion);
            } else {
                Web.metodoNoPermitido(intercambio);
            }
        } else if (ruta.equals("/admin/productos")) {
            if (metodo.equals("POST")) {
                agregarProducto(intercambio, sesion);
            } else if (lectura) {
                Web.redirigir(intercambio, "/admin#productos");
            } else {
                Web.metodoNoPermitido(intercambio);
            }
        } else if (ruta.equals("/admin/inventario")) {
            if (metodo.equals("POST")) {
                registrarMovimiento(intercambio, sesion);
            } else if (lectura) {
                Web.redirigir(intercambio, "/admin#inventario");
            } else {
                Web.metodoNoPermitido(intercambio);
            }
        } else {
            Web.enviarHtml(intercambio, 404, "<h1>Página no encontrada.</h1>");
        }
    }

    private boolean validarToken(HttpExchange intercambio, AccesoAdmin.Sesion sesion, Map<String, String> campos)
            throws IOException {
        if (sesion.token().equals(campos.get("token"))) {
            return true;
        }
        Web.enviarHtml(intercambio, 403, "<h1>Vuelve a abrir Admin e inténtalo otra vez.</h1>");
        return false;
    }

    private void agregarProducto(HttpExchange intercambio, AccesoAdmin.Sesion sesion) throws IOException {
        Map<String, String> campos = Web.leerFormulario(intercambio);
        if (!validarToken(intercambio, sesion, campos)) {
            return;
        }

        String nombre = valor(campos, "nombre");
        String descripcion = valor(campos, "descripcion");
        String imagen = valor(campos, "imagen");
        Categoria categoria = Categoria.desdeClave(valor(campos, "categoria"));
        List<String> errores = new ArrayList<>();
        if (nombre.isEmpty() || nombre.length() > 100) {
            errores.add("Escribe un nombre de hasta 100 caracteres.");
        }
        if (descripcion.isEmpty() || descripcion.length() > 500) {
            errores.add("Escribe una descripción de hasta 500 caracteres.");
        }
        if (categoria == null) {
            errores.add("Selecciona una categoría.");
        }
        if (!imagen.matches(TIPOS_IMAGEN) || !Files.isRegularFile(imagenes.resolve(imagen))) {
            errores.add("Selecciona una imagen del catálogo.");
        }
        if (!errores.isEmpty()) {
            mostrar(intercambio, 400, ContactoHandler.listaDeErrores(errores), campos, sesion);
            return;
        }
        try {
            Producto producto = new Producto(categoria, nombre, imagen, descripcion);
            if (mysql.usaCatalogo()) {
                mysql.guardarProducto(producto);
            } else {
                baseDatos.guardarProducto(producto);
            }
        } catch (IOException | SQLException e) {
            System.err.println("No se pudo guardar el producto: " + e.getMessage());
            mostrar(intercambio, 503, ContactoHandler.listaDeErrores(List.of("No se pudo guardar el producto.")), campos, sesion);
            return;
        }
        Web.redirigir(intercambio, "/admin?guardado=1#productos");
    }

    private void registrarMovimiento(HttpExchange intercambio, AccesoAdmin.Sesion sesion) throws IOException {
        Map<String, String> campos = Web.leerFormulario(intercambio);
        if (!validarToken(intercambio, sesion, campos)) {
            return;
        }

        long producto;
        int cantidad;
        UUID operacion;
        String tipo = valor(campos, "tipo");
        try {
            producto = Long.parseLong(valor(campos, "producto"));
            cantidad = Integer.parseInt(valor(campos, "cantidad"));
            operacion = UUID.fromString(valor(campos, "operacion"));
        } catch (IllegalArgumentException e) {
            errorInventario(intercambio, 400, "Selecciona un producto e indica cuántas unidades registrar.", sesion);
            return;
        }
        if (producto <= 0 || cantidad <= 0 || cantidad > 1_000_000
                || !(tipo.equals("venta") || tipo.equals("entrada"))) {
            errorInventario(intercambio, 400, "Selecciona un movimiento e indica entre 1 y 1.000.000 de unidades.", sesion);
            return;
        }

        try {
            if (cargarProductos().stream().noneMatch(p -> p.getId() == producto)) {
                errorInventario(intercambio, 400, "El producto ya no está en el catálogo.", sesion);
                return;
            }
            int movimiento = tipo.equals("venta") ? -cantidad : cantidad;
            if (!baseDatos.registrarMovimiento(origenCatalogo(), producto, movimiento, operacion)) {
                errorInventario(intercambio, 409, "La venta supera las unidades disponibles.", sesion);
                return;
            }
        } catch (IOException | SQLException e) {
            System.err.println("No se pudo registrar el movimiento de inventario: " + e.getMessage());
            errorInventario(intercambio, 503, "No se pudo registrar el movimiento.", sesion);
            return;
        }
        Web.redirigir(intercambio, "/admin?movimiento=1#inventario");
    }

    private void errorInventario(HttpExchange intercambio, int estado, String error, AccesoAdmin.Sesion sesion)
            throws IOException {
        mostrar(intercambio, estado, ContactoHandler.listaDeErrores(List.of(error)), Map.of(), sesion);
    }

    private List<Producto> cargarProductos() throws IOException, SQLException {
        return mysql.usaCatalogo() ? mysql.cargarProductos() : baseDatos.cargarProductos();
    }

    private String origenCatalogo() {
        return mysql.usaCatalogo() ? "mysql" : "h2";
    }

    private void mostrar(HttpExchange intercambio, int estado, String aviso, Map<String, String> campos,
                         AccesoAdmin.Sesion sesion) throws IOException {
        List<Producto> catalogo = List.of();
        Map<Long, BaseDatos.InventarioProducto> inventario = baseDatos.cargarInventario(origenCatalogo());
        String productos;
        String mensajes;
        boolean catalogoDisponible = true;
        try {
            catalogo = cargarProductos();
            productos = filasProductos(catalogo, inventario);
        } catch (SQLException e) {
            productos = filaVacia(5, "No se pudo consultar el catálogo en MySQL.");
            catalogoDisponible = false;
        }
        try {
            mensajes = mysql.configurado() ? filasMensajes(mysql.cargarMensajes())
                    : filaVacia(5, "Configura la conexión MySQL para consultar mensajes.");
        } catch (SQLException e) {
            mensajes = filaVacia(5, "No se pudieron consultar los mensajes en MySQL.");
        }

        StringBuilder categorias = new StringBuilder();
        for (Categoria categoria : Categoria.values()) {
            opcion(categorias, categoria.getClave(), categoria.getTitulo(), valor(campos, "categoria"));
        }
        StringBuilder archivos = new StringBuilder();
        try (Stream<Path> rutas = Files.list(imagenes)) {
            rutas.filter(Files::isRegularFile).map(ruta -> ruta.getFileName().toString())
                    .filter(nombre -> nombre.matches(TIPOS_IMAGEN)).sorted()
                    .forEach(nombre -> opcion(archivos, nombre, nombre, valor(campos, "imagen")));
        }

        StringBuilder opcionesInventario = new StringBuilder();
        long stock = 0;
        int agotados = 0;
        for (Producto producto : catalogo) {
            long unidades = inventario.getOrDefault(producto.getId(), BaseDatos.InventarioProducto.VACIO).stock();
            stock += unidades;
            if (unidades == 0) {
                agotados++;
            }
            opcion(opcionesInventario, Long.toString(producto.getId()),
                    producto.getNombre() + " (" + unidades + " disponibles)", "");
        }

        ZonedDateTime ahora = ZonedDateTime.now(BOGOTA);
        Map<String, String> datos = new HashMap<>();
        datos.put("AVISO", aviso);
        datos.put("TOKEN", Web.atributoValue(sesion.token()));
        datos.put("OPERACION", Web.atributoValue(UUID.randomUUID().toString()));
        datos.put("NOMBRE", Web.atributoValue(valor(campos, "nombre")));
        datos.put("DESCRIPCION", Web.escapar(valor(campos, "descripcion")));
        datos.put("CATEGORIAS", categorias.toString());
        datos.put("IMAGENES", archivos.toString());
        datos.put("PRODUCTOS", productos);
        datos.put("MENSAJES", mensajes);
        datos.put("OPINIONES", filasOpiniones(baseDatos.cargarOpiniones()));
        datos.put("ORIGEN_CATALOGO", mysql.usaCatalogo() ? "Catálogo de MySQL" : "Catálogo local de H2");
        datos.put("RELOJ", Web.escapar(RELOJ.format(ahora)));
        datos.put("VENTAS", Long.toString(inventario.values().stream().mapToLong(BaseDatos.InventarioProducto::ventas).sum()));
        datos.put("UNIDADES_VENDIDAS", Long.toString(inventario.values().stream().mapToLong(BaseDatos.InventarioProducto::unidadesVendidas).sum()));
        datos.put("STOCK", catalogoDisponible ? Long.toString(stock) : "—");
        datos.put("AGOTADOS", catalogoDisponible ? Integer.toString(agotados) : "—");
        datos.put("PRODUCTOS_INVENTARIO", opcionesInventario.toString());
        Web.enviarHtml(intercambio, estado, Web.plantilla(plantilla, datos));
    }

    private static String valor(Map<String, String> campos, String clave) {
        return campos.getOrDefault(clave, "").strip();
    }

    private static void opcion(StringBuilder html, String valor, String texto, String elegida) {
        html.append("<option ").append(Web.atributoValue(valor));
        if (valor.equals(elegida)) {
            html.append(" selected");
        }
        html.append(">").append(Web.escapar(texto)).append("</option>");
    }

    private static String filasProductos(List<Producto> productos, Map<Long, BaseDatos.InventarioProducto> inventario) {
        StringBuilder html = new StringBuilder();
        for (Producto p : productos) {
            long stock = inventario.getOrDefault(p.getId(), BaseDatos.InventarioProducto.VACIO).stock();
            fila(html, p.getNombre(), p.getCategoria().getTitulo(), p.getImagen(), p.getDescripcion(), Long.toString(stock));
        }
        return html.isEmpty() ? filaVacia(5, "No hay productos.") : html.toString();
    }

    private static String filasMensajes(List<BaseMySql.MensajeRecibido> mensajes) {
        StringBuilder html = new StringBuilder();
        for (BaseMySql.MensajeRecibido m : mensajes) {
            fila(html, m.fecha().format(FECHA), m.nombre(), m.correo(), m.texto(), m.leido() ? "Leído" : "Nuevo");
        }
        return html.isEmpty() ? filaVacia(5, "No hay mensajes.") : html.toString();
    }

    private static String filasOpiniones(List<Opinion> opiniones) {
        StringBuilder html = new StringBuilder();
        for (Opinion o : opiniones) {
            fila(html, o.getFecha().toString(), o.getNombre(), o.getEstrellas() + " de 5", o.getComentario());
        }
        return html.isEmpty() ? filaVacia(4, "No hay opiniones.") : html.toString();
    }

    private static void fila(StringBuilder html, String... celdas) {
        html.append("<tr>");
        for (String celda : celdas) {
            html.append("<td>").append(Web.escapar(celda)).append("</td>");
        }
        html.append("</tr>");
    }

    private static String filaVacia(int columnas, String texto) {
        return "<tr><td colspan=\"" + columnas + "\">" + Web.escapar(texto) + "</td></tr>";
    }
}
