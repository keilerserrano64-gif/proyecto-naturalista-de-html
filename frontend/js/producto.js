// Página de un producto (producto.html?id=21): datos, cantidad, Agregar al carrito, Comprar ahora
// y "También te puede interesar". Todo sale de la API pública.
document.addEventListener('DOMContentLoaded', async () => {
    const nn = window.naturalnet;
    const pagina = document.getElementById('pagina-producto');
    if (!nn || !nn.puedeVer || !pagina) return;

    const textoId = new URLSearchParams(location.search).get('id') || '';
    const id = /^\d+$/.test(textoId) ? Number(textoId) : NaN;

    function noExiste() {
        nn.avisar('error', 'Ese producto no existe.');
        location.replace('/productos.html');
    }
    if (!id) {
        noExiste();
        return;
    }

    let producto;
    let categorias;
    let relacionados;
    try {
        [producto, categorias, relacionados] = await Promise.all([
            nn.api('/api/productos/' + id, { publico: true }),
            nn.api('/api/categorias', { publico: true }),
            nn.api('/api/productos/' + id + '/relacionados', { publico: true })
        ]);
    } catch (error) {
        if (error.status === 404) {
            noExiste();
        }
        return;
    }

    const categoria = categorias.find(c => c.clave === producto.categoria) || { clave: producto.categoria, nombre: producto.categoria };
    const campos = nombre => pagina.querySelectorAll(`[data-campo="${nombre}"]`);
    const poner = (nombre, texto) => campos(nombre).forEach(e => { e.textContent = texto; });

    document.title = producto.nombre + ' | Naturalnet';
    poner('nombre', producto.nombre);
    poner('categoria', categoria.nombre);
    poner('precio', nn.pesos(producto.precio));
    poner('descripcion', producto.descripcion);
    campos('categoria-enlace').forEach(a => {
        a.textContent = categoria.nombre;
        a.href = '/productos.html?categoria=' + encodeURIComponent(categoria.clave);
    });
    campos('imagen').forEach(img => {
        img.src = '/img/productos/' + encodeURIComponent(producto.imagen);
        img.alt = producto.nombre;
    });
    campos('editar').forEach(a => { a.href = '/admin-producto-form.html?id=' + producto.id; });

    const agotado = producto.existencias <= 0;
    const existencias = pagina.querySelector.bind(pagina);
    existencias('[data-existencias="agotado"]').hidden = !agotado;
    const quedan = existencias('[data-existencias="quedan"]');
    quedan.hidden = agotado || producto.existencias > 5;
    quedan.textContent = '¡Solo quedan ' + producto.existencias + '!';
    const disponible = existencias('[data-existencias="disponible"]');
    disponible.hidden = producto.existencias <= 5;
    disponible.textContent = 'Disponible: ' + producto.existencias + ' unidades';

    const form = pagina.querySelector('form.detalle-compra');
    form.hidden = agotado || !nn.puedeComprar();
    form.elements.productoId.value = producto.id;
    form.elements.cantidad.max = nn.carrito.tope(producto);

    if (relacionados.length > 0) {
        const fila = pagina.querySelector('.relacionados .productos-grid');
        for (const otro of relacionados) {
            fila.append(nn.tarjetaProducto(otro));
        }
        pagina.querySelector('.relacionados').hidden = false;
    }
    pagina.hidden = false;
});
