package naturalnet;

/** Un producto de la tienda naturista. */
final class Producto {

    private final long id;
    private final Categoria categoria;
    private final String nombre;
    private final String imagen;
    private final String descripcion;

    Producto(Categoria categoria, String nombre, String imagen, String descripcion) {
        this(0, categoria, nombre, imagen, descripcion);
    }

    Producto(long id, Categoria categoria, String nombre, String imagen, String descripcion) {
        this.id = id;
        this.categoria = categoria;
        this.nombre = nombre;
        this.imagen = imagen;
        this.descripcion = descripcion;
    }

    long getId() {
        return id;
    }

    Categoria getCategoria() {
        return categoria;
    }

    String getNombre() {
        return nombre;
    }

    String getImagen() {
        return imagen;
    }

    String getDescripcion() {
        return descripcion;
    }

    /**
     * true si cada palabra buscada es el comienzo de alguna palabra del producto.
     * Sin importar tildes ni mayúsculas: "te" encuentra "Té verde", pero no "contiene".
     *
     * @param incluirDescripcion false = mirar solo el nombre; true = nombre y descripción
     */
    boolean coincideCon(String textoNormalizado, boolean incluirDescripcion) {
        if (textoNormalizado.isEmpty()) {
            return true;
        }
        String dondeBuscar = incluirDescripcion ? nombre + " " + descripcion : nombre;
        String[] palabrasProducto = Web.normalizar(dondeBuscar).split("[^a-z0-9]+");
        for (String buscada : textoNormalizado.split("[^a-z0-9]+")) {
            if (!buscada.isEmpty() && !empiezaAlgunaPalabra(palabrasProducto, buscada)) {
                return false;
            }
        }
        return true;
    }

    private static boolean empiezaAlgunaPalabra(String[] palabras, String inicio) {
        for (String palabra : palabras) {
            if (palabra.startsWith(inicio)) {
                return true;
            }
        }
        return false;
    }

    /** El HTML de la tarjeta del producto, igual al que tenía la página original. */
    String comoHtml() {
        String nombreSeguro = Web.escapar(nombre);
        return "        <article class=\"producto\">\n"
                + "            <img src=\"../img/productos/" + Web.escapar(imagen) + "\" alt=\"" + nombreSeguro + "\">\n"
                + "            <h3>" + nombreSeguro + "</h3>\n"
                + "            <p>" + Web.escapar(descripcion) + "</p>\n"
                + "        </article>\n";
    }
}
