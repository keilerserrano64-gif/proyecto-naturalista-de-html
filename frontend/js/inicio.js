// Inicio: "Productos destacados" = los 3 primeros productos de cada categoría (API pública).
document.addEventListener('DOMContentLoaded', async () => {
    const nn = window.naturalnet;
    const seccion = document.getElementById('destacados');
    if (!nn || !nn.puedeVer || !seccion) return;

    const POR_CATEGORIA = 3;
    try {
        const [categorias, productos] = await Promise.all([
            nn.api('/api/categorias', { publico: true }),
            nn.api('/api/productos', { publico: true })
        ]);
        for (const categoria of categorias) {
            const primeros = productos.filter(p => p.categoria === categoria.clave).slice(0, POR_CATEGORIA);
            if (primeros.length === 0) continue;

            const grupo = nn.el('div', 'grupo');
            const titulo = nn.el('h3');
            const ver = nn.el('a', 'ver-categoria', 'Ver todos');
            ver.href = '/productos.html?categoria=' + encodeURIComponent(categoria.clave);
            titulo.append(nn.el('span', null, categoria.nombre), ' ', ver);

            const fila = nn.el('div', 'productos-grid');
            for (const producto of primeros) {
                fila.append(nn.tarjetaProducto(producto));
            }
            grupo.append(titulo, fila);
            seccion.append(grupo);
        }
        seccion.hidden = productos.length === 0;
    } catch (error) {
        // Sin conexión con la API: la sección se queda escondida.
    }
});
