// Búsqueda en vivo del catálogo (productos.html).
// Al escribir o cambiar la categoría, espera 300 ms, pide /api/productos y redibuja
// las tarjetas sin recargar la página. Si JavaScript falla, el formulario normal sigue funcionando.
document.addEventListener('DOMContentLoaded', () => {
    const formulario = document.getElementById('buscador');
    const resultados = document.getElementById('resultados');
    const resumen = document.getElementById('resumen');
    if (!formulario || !resultados || !resumen) {
        return;
    }

    const campoBuscar = formulario.elements.buscar;
    const campoCategoria = formulario.elements.categoria;
    const urlApi = resultados.dataset.api || '/api/productos';
    const carpetaImagenes = resultados.dataset.img || '/img/productos/';
    const urlCatalogo = formulario.getAttribute('action') || '/productos';

    // Las categorías salen del <select>, en el mismo orden: clave -> nombre visible.
    const categorias = [];
    for (const opcion of campoCategoria.options) {
        if (opcion.value) {
            categorias.push({ clave: opcion.value, nombre: opcion.textContent.trim() });
        }
    }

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
            const respuesta = await fetch(urlApi + '?' + parametros.toString(), {
                headers: { 'Accept': 'application/json' }
            });
            if (!respuesta.ok) {
                return; // Se queda lo que había; el botón Buscar sigue funcionando.
            }
            const productos = await respuesta.json();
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
            const aviso = document.createElement('p');
            aviso.className = 'sin-resultados';
            aviso.textContent = 'No encontramos productos con esa búsqueda. '
                + 'Prueba con otra palabra, por ejemplo «té» o «vitamina».';
            resultados.append(aviso);
            return;
        }

        for (const categoria of categorias) {
            const deEsta = productos.filter(p => p.categoria === categoria.clave);
            if (deEsta.length === 0) continue;

            const grupo = document.createElement('section');
            grupo.className = 'grupo';

            const titulo = document.createElement('h2');
            const nombre = document.createElement('span');
            nombre.textContent = categoria.nombre;
            const contador = document.createElement('span');
            contador.className = 'contador';
            contador.textContent = '(' + deEsta.length + ')';
            titulo.append(nombre, ' ', contador);

            const fila = document.createElement('div');
            fila.className = 'productos-grid';
            for (const producto of deEsta) {
                fila.append(tarjeta(producto));
            }

            grupo.append(titulo, fila, document.createElement('hr'));
            resultados.append(grupo);
        }
    }

    function tarjeta(producto) {
        const articulo = document.createElement('article');
        articulo.className = 'producto';

        const imagen = document.createElement('img');
        imagen.src = carpetaImagenes + encodeURIComponent(producto.imagen);
        imagen.alt = producto.nombre;
        imagen.loading = 'lazy';

        const nombre = document.createElement('h3');
        nombre.textContent = producto.nombre;

        const descripcion = document.createElement('p');
        descripcion.textContent = producto.descripcion;

        articulo.append(imagen, nombre, descripcion);
        return articulo;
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

        const span = document.createElement('span');
        span.textContent = frase;
        resumen.replaceChildren(span);

        if (texto || categoria) {
            const enlace = document.createElement('a');
            enlace.href = urlCatalogo;
            enlace.textContent = 'Ver todos';
            enlace.addEventListener('click', evento => {
                evento.preventDefault();
                campoBuscar.value = '';
                campoCategoria.value = '';
                buscar();
            });
            resumen.append(' ', enlace);
        }
    }

    campoBuscar.addEventListener('input', programarBusqueda);
    campoCategoria.addEventListener('change', () => {
        clearTimeout(espera);
        buscar();
    });
});
