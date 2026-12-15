// Catálogo (productos.html).
// Al abrir la página pide /api/categorias y /api/productos (con ?buscar= y ?categoria= de la dirección).
// Al escribir o cambiar la categoría, espera 300 ms, vuelve a pedir /api/productos y redibuja
// las tarjetas sin recargar la página.
document.addEventListener('DOMContentLoaded', async () => {
    const nn = window.naturalnet;
    const formulario = document.getElementById('buscador');
    const resultados = document.getElementById('resultados');
    const resumen = document.getElementById('resumen');
    if (!nn || !nn.puedeVer || !formulario || !resultados || !resumen) {
        return;
    }

    const campoBuscar = formulario.elements.buscar;
    const campoCategoria = formulario.elements.categoria;
    const urlCatalogo = '/productos.html';

    // Las categorías llenan el <select>, en orden: clave -> nombre visible.
    let categorias = [];
    try {
        categorias = await nn.api('/api/categorias', { publico: true });
    } catch (error) {
        categorias = [];
    }
    const parametrosIniciales = new URLSearchParams(location.search);
    for (const categoria of categorias) {
        const opcion = nn.el('option', null, categoria.nombre);
        opcion.value = categoria.clave;
        campoCategoria.append(opcion);
    }
    campoBuscar.value = parametrosIniciales.get('buscar') || '';
    const elegida = parametrosIniciales.get('categoria') || '';
    campoCategoria.value = categorias.some(c => c.clave === elegida) ? elegida : '';

    let espera = null;
    let ultimaPeticion = 0;

    function programarBusqueda() {
        clearTimeout(espera);
        espera = setTimeout(buscar, 300);
    }

    async function buscar() {
        const texto = campoBuscar.value.trim();
        const categoria = campoCategoria.value;
        const parametros = new URLSearchParams();
        if (texto) parametros.set('buscar', texto);
        if (categoria) parametros.set('categoria', categoria);

        const numero = ++ultimaPeticion;
        try {
            const productos = await nn.api('/api/productos?' + parametros.toString(), { publico: true });
            if (numero !== ultimaPeticion) {
                return; // Llegó tarde: ya hay una búsqueda más nueva.
            }
            dibujar(productos);
            escribirResumen(productos.length, texto, categoria);
            const query = parametros.toString();
            history.replaceState(null, '', query ? urlCatalogo + '?' + query : urlCatalogo);
        } catch (error) {
            // Sin conexión con el servidor: no se cambia nada.
        }
    }

    function dibujar(productos) {
        resultados.replaceChildren();

        if (productos.length === 0) {
            resultados.append(nn.el('p', 'sin-resultados', 'No encontramos productos con esa búsqueda. '
                + 'Prueba con otra palabra, por ejemplo «té» o «vitamina».'));
            return;
        }

        for (const categoria of categorias) {
            const deEsta = productos.filter(p => p.categoria === categoria.clave);
            if (deEsta.length === 0) continue;

            const grupo = nn.el('section', 'grupo');
            const titulo = nn.el('h2');
            titulo.append(nn.el('span', null, categoria.nombre), ' ',
                nn.el('span', 'contador', '(' + deEsta.length + ')'));

            const fila = nn.el('div', 'productos-grid');
            for (const producto of deEsta) {
                fila.append(nn.tarjetaProducto(producto));
            }

            grupo.append(titulo, fila, document.createElement('hr'));
            resultados.append(grupo);
        }
    }

    // El mismo texto que arma ProductoService.resumen en Java.
    function escribirResumen(cantidad, texto, clave) {
        const categoria = categorias.find(c => c.clave === clave);
        let frase;
        if (!texto && !categoria) {
            frase = 'Mostrando los ' + cantidad + ' productos de la tienda.';
        } else {
            frase = cantidad === 1 ? 'Se encontró 1 producto' : 'Se encontraron ' + cantidad + ' productos';
            if (texto) frase += ' para «' + texto + '»';
            if (categoria) frase += ' en ' + categoria.nombre;
            frase += '.';
        }

        resumen.replaceChildren(nn.el('span', null, frase));

        if (texto || categoria) {
            const enlace = nn.el('a', null, 'Ver todos');
            enlace.href = urlCatalogo;
            enlace.addEventListener('click', evento => {
                evento.preventDefault();
                campoBuscar.value = '';
                campoCategoria.value = '';
                buscar();
            });
            resumen.append(' ', enlace);
        }
    }

    formulario.addEventListener('submit', evento => {
        evento.preventDefault();
        clearTimeout(espera);
        buscar();
    });
    campoBuscar.addEventListener('input', programarBusqueda);
    campoCategoria.addEventListener('change', () => {
        clearTimeout(espera);
        buscar();
    });

    buscar();
});
