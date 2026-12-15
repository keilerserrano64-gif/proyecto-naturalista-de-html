// Página del carrito (/carrito). El carrito está en este navegador (localStorage);
// los nombres, precios y unidades disponibles se piden a la API pública cada vez.
document.addEventListener('DOMContentLoaded', () => {
    const nn = window.naturalnet;
    const main = document.querySelector('main.tienda');
    if (!nn || !nn.puedeVer || !main) return;

    const vacio = main.querySelector('.carrito-vacio');
    const lleno = main.querySelector('.carrito');
    const lista = main.querySelector('.carrito-lineas');
    const campo = nombre => main.querySelector(`[data-campo="${nombre}"]`);

    function unidadesTexto(cantidad) {
        return cantidad === 1 ? '1 unidad' : cantidad + ' unidades';
    }

    // Las mismas reglas que tenía CarritoService.cambiar en Java. Devuelve el aviso.
    function cambiar(producto, cantidad) {
        if (cantidad <= 0) {
            nn.carrito.quitar(producto.id);
            return { tipo: 'exito', texto: 'Producto quitado del carrito.' };
        }
        if (producto.existencias <= 0) {
            nn.carrito.quitar(producto.id);
            return { tipo: 'error', texto: 'Ese producto ya no está disponible y se quitó del carrito.' };
        }
        const tope = nn.carrito.tope(producto);
        nn.carrito.poner(producto.id, Math.min(cantidad, tope));
        if (cantidad > tope) {
            return { tipo: 'exito', texto: 'Solo se pueden pedir ' + unidadesTexto(tope) + ' de ' + producto.nombre + '.' };
        }
        return { tipo: 'exito', texto: 'Cantidad actualizada.' };
    }

    function linea(producto, cantidad) {
        const faltan = cantidad > producto.existencias;
        const li = nn.el('li', 'carrito-linea' + (faltan ? ' sin-unidades' : ''));

        const imagen = nn.el('img');
        imagen.src = '/img/productos/' + encodeURIComponent(producto.imagen);
        imagen.alt = producto.nombre;

        const datos = nn.el('div', 'carrito-producto');
        datos.append(nn.el('h2', null, producto.nombre), nn.el('span', 'precio-unidad', nn.pesos(producto.precio) + ' c/u'));
        if (producto.existencias === 0) {
            datos.append(nn.el('span', 'error', 'Se agotó: quítalo para poder pagar.'));
        } else if (faltan) {
            datos.append(nn.el('span', 'error', 'Solo quedan ' + producto.existencias + '. Baja la cantidad para poder pagar.'));
        }

        const formCantidad = nn.el('form', 'carrito-cantidad');
        formCantidad.method = 'post';
        formCantidad.action = '/carrito/' + producto.id;
        const etiqueta = nn.el('label', null, 'Cantidad');
        etiqueta.htmlFor = 'cantidad-' + producto.id;
        const entrada = nn.el('input');
        entrada.type = 'number';
        entrada.name = 'cantidad';
        entrada.id = 'cantidad-' + producto.id;
        entrada.value = cantidad;
        entrada.min = 0;
        entrada.max = nn.carrito.tope(producto);
        entrada.required = true;
        const actualizar = nn.el('button', 'boton boton-secundario boton-chico', 'Actualizar');
        actualizar.type = 'submit';
        formCantidad.append(etiqueta, entrada, actualizar);
        formCantidad.addEventListener('submit', evento => {
            evento.preventDefault();
            const aviso = cambiar(producto, Number(entrada.value));
            recargar(aviso);
        });

        const subtotal = nn.el('strong', 'carrito-subtotal', nn.pesos(producto.precio * cantidad));

        const formQuitar = nn.el('form', 'carrito-quitar');
        formQuitar.method = 'post';
        formQuitar.action = '/carrito/' + producto.id + '/quitar';
        const quitar = nn.el('button', 'boton-texto', 'Quitar');
        quitar.type = 'submit';
        quitar.setAttribute('aria-label', 'Quitar ' + producto.nombre);
        formQuitar.append(quitar);
        formQuitar.addEventListener('submit', evento => {
            evento.preventDefault();
            nn.carrito.quitar(producto.id);
            recargar({ tipo: 'exito', texto: 'Producto quitado del carrito.' });
        });

        li.append(imagen, datos, formCantidad, subtotal, formQuitar);
        return li;
    }

    // Como antes (formulario + redirección): se guarda el aviso y se vuelve a pintar todo.
    async function recargar(aviso) {
        await pintar();
        if (aviso) nn.mostrarAviso(aviso.tipo, aviso.texto);
        window.scrollTo(0, 0);
    }

    async function pintar() {
        let productos;
        try {
            productos = await nn.api('/api/productos', { publico: true });
        } catch (error) {
            nn.mostrarAviso('error', error.message);
            return;
        }
        const porId = new Map(productos.map(p => [p.id, p]));
        // Los productos que ya no existen se quitan del carrito.
        const lineas = nn.carrito.leer().filter(l => porId.has(l.productoId));
        nn.carrito.guardar(lineas);

        lista.replaceChildren();
        let total = 0;
        let unidades = 0;
        let faltan = false;
        for (const l of lineas) {
            const producto = porId.get(l.productoId);
            lista.append(linea(producto, l.cantidad));
            total += producto.precio * l.cantidad;
            unidades += l.cantidad;
            faltan = faltan || l.cantidad > producto.existencias;
        }

        vacio.hidden = lineas.length > 0;
        lleno.hidden = lineas.length === 0;
        campo('unidades').textContent = 'Productos (' + unidades + ')';
        campo('subtotal').textContent = nn.pesos(total);
        campo('total').textContent = nn.pesos(total);
        campo('pagar').hidden = faltan;
        campo('faltan').hidden = !faltan;
    }

    main.querySelector('form[data-accion="vaciar"]').addEventListener('submit', evento => {
        evento.preventDefault();
        nn.carrito.vaciar();
        recargar({ tipo: 'exito', texto: 'Vaciaste el carrito.' });
    });

    pintar();
});
