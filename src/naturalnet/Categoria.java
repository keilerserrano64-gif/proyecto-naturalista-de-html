package naturalnet;

/** Las categorías de la tienda, en el orden en que se muestran. */
enum Categoria {
    VITAMINAS("vitaminas", "Vitaminas y Minerales"),
    TES("tes", "Tés Naturales"),
    MIELES("mieles", "Mieles y Endulzantes");

    private final String clave;
    private final String titulo;

    Categoria(String clave, String titulo) {
        this.clave = clave;
        this.titulo = titulo;
    }

    String getClave() {
        return clave;
    }

    String getTitulo() {
        return titulo;
    }

    /** Busca la categoría por su clave ("tes"). Devuelve null si no existe. */
    static Categoria desdeClave(String clave) {
        for (Categoria categoria : values()) {
            if (categoria.clave.equals(clave)) {
                return categoria;
            }
        }
        return null;
    }
}
