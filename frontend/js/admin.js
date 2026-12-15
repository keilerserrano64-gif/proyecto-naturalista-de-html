// Páginas de administración (solo personal: lo revisa comun.js y la API responde 403 a los demás).
// Todo va a /api/... con el token (Authorization: Bearer). Después de guardar o borrar se recarga
// la página con un aviso, igual que antes.

// Pregunta antes de borrar: cualquier botón con data-confirm="...".
document.addEventListener('submit', evento => {
    const formulario = evento.target;
    const boton = evento.submitter;

    let pregunta = boton && boton.dataset.confirm;
    if (!pregunta && formulario.getAttribute('action')?.endsWith('/borrar')) {
        pregunta = '¿Seguro que quieres borrar?';
    }

    if (pregunta && !window.confirm(pregunta)) {
        evento.preventDefault();
    }
});

document.addEventListener('DOMContentLoaded', () => {
    const nn = window.naturalnet;
    if (!nn || !nn.puedeVer) return;
    const { api, el, pesos, fecha } = nn;
    const campo = nombre => document.querySelector(`[data-campo="${nombre}"]`);
    const plural = (n, uno, varios) => (n === 1 ? uno : varios);

    // Formulario que hace una petición a la API. Corre después de la pregunta de arriba.
    function alEnviar(form, accion) {
        document.addEventListener('submit', async evento => {
            if (evento.target !== form || evento.defaultPrevented) return;
            evento.preventDefault();
            const boton = evento.submitter || form.querySelector('button');
            if (boton) boton.disabled = true;
            try {
                await accion();
            } finally {
                if (boton) boton.disabled = false;
            }
        });
    }

    function boton(texto, clase, confirmar) {
        const b = el('button', clase, texto);
        b.type = 'submit';
        if (confirmar) b.dataset.confirm = confirmar;
        return b;
    }

    function formulario(action, ...hijos) {
        const f = el('form');
        f.method = 'post';
        f.action = action;
        f.append(...hijos);
        return f;
    }

    function celda(texto, clase) {
        return el('td', clase, texto);
    }

    function recargarCon(tipo, texto) {
        nn.avisar(tipo, texto);
        location.reload();
    }

    // Error de la API: 401 ya lo atiende comun.js (manda a Entrar).
    function falla(error, noExiste) {
        if (error.status === 401) return;
        recargarCon('error', error.status === 404 && noExiste ? noExiste : error.message);
    }

    const paginas = {

        // ---------- Panel ----------
        async 'admin'() {
            const r = await api('/api/admin/resumen');
            campo('productos').textContent = r.productos;
            campo('productos-detalle').textContent = 'productos en ' + r.categorias + ' categorías';
            campo('ventas').textContent = r.ventas.cantidad;
            campo('ventas-detalle').textContent = plural(r.ventas.cantidad, 'pedido', 'pedidos')
                + ' · ' + pesos(r.ventas.totalVendido) + ' vendidos';
            const pendientes = campo('ventas-pendientes');
            pendientes.hidden = r.ventas.pendientes === 0;
            pendientes.textContent = '· ' + r.ventas.pendientes + ' ' + plural(r.ventas.pendientes, 'pendiente', 'pendientes');
            campo('mensajes').textContent = r.mensajes;
            campo('mensajes-detalle').textContent = plural(r.mensajes, 'mensaje recibido', 'mensajes recibidos');
            const nuevos = campo('mensajes-nuevos');
            nuevos.hidden = r.mensajesNuevos === 0;
            nuevos.textContent = '· ' + r.mensajesNuevos + ' ' + plural(r.mensajesNuevos, 'nuevo', 'nuevos');
            campo('opiniones').textContent = r.opiniones;
            campo('opiniones-detalle').textContent = r.opiniones === 0
                ? 'todavía no hay opiniones' : 'promedio ' + Number(r.promedio).toFixed(1) + ' de 5';
            campo('personal').textContent = r.personal;
            campo('personal-detalle').textContent = plural(r.personal, 'administrador', 'administradores')
                + ' · ' + r.clientes + ' ' + plural(r.clientes, 'cliente registrado', 'clientes registrados');
        },

        // ---------- Productos ----------
        async 'admin-productos'() {
            const [productos, categorias] = await Promise.all([
                api('/api/productos', { publico: true }),
                api('/api/categorias', { publico: true })
            ]);
            // Como antes: ordenados por categoría y luego por id.
            const orden = new Map(categorias.map((c, i) => [c.clave, i]));
            productos.sort((a, b) => (orden.get(a.categoria) - orden.get(b.categoria)) || (a.id - b.id));
            const nombreCategoria = new Map(categorias.map(c => [c.clave, c.nombre]));

            campo('contador').textContent = '(' + productos.length + ')';
            campo('vacio').hidden = productos.length > 0;
            document.querySelector('.admin-tabla').hidden = productos.length === 0;

            const cuerpo = document.querySelector('tbody');
            for (const p of productos) {
                const fila = el('tr');
                const imagen = el('img', 'miniatura');
                imagen.src = '/img/productos/' + encodeURIComponent(p.imagen);
                imagen.alt = p.nombre;
                imagen.loading = 'lazy';
                const tdImagen = el('td');
                tdImagen.append(imagen);
                const tdCategoria = el('td');
                tdCategoria.append(el('span', 'etiqueta-categoria', nombreCategoria.get(p.categoria) || p.categoria));
                const agotado = p.existencias <= 0;

                const editar = el('a', 'boton boton-chico', 'Editar');
                editar.href = '/admin-producto-form.html?id=' + p.id;
                const borrar = formulario('/admin/productos/' + p.id + '/borrar',
                    boton('Borrar', 'boton boton-chico boton-peligro', '¿Seguro que quieres borrar?'));
                alEnviar(borrar, async () => {
                    try {
                        await api('/api/productos/' + p.id, { method: 'DELETE' });
                        recargarCon('exito', 'Producto borrado');
                    } catch (error) {
                        falla(error, 'Ese producto ya no existe.');
                    }
                });
                const acciones = el('td', 'admin-acciones');
                acciones.append(editar, ' ', borrar);

                fila.append(tdImagen, celda(p.nombre, 'admin-nombre'), tdCategoria,
                    celda(pesos(p.precio), 'admin-precio'),
                    celda(agotado ? 'Agotado' : String(p.existencias), 'admin-existencias' + (agotado ? ' agotado' : '')),
                    celda(p.descripcion, 'admin-descripcion'), acciones);
                cuerpo.append(fila);
            }
        },

        // ---------- Nuevo / Editar producto ----------
        async 'admin-producto-form'() {
            const textoId = new URLSearchParams(location.search).get('id') || '';
            const id = /^\d+$/.test(textoId) ? Number(textoId) : null;
            const titulo = id ? 'Editar producto' : 'Nuevo producto';
            document.title = titulo + ' | Naturalnet';
            campo('titulo').textContent = titulo;

            const form = document.querySelector('form.admin-form');
            form.action = id ? '/admin/productos/' + id : '/admin/productos';
            const select = form.elements.categoriaId;
            const vista = form.querySelector('.vista-previa');

            const categorias = await api('/api/categorias', { publico: true });
            for (const c of categorias) {
                const opcion = el('option', null, c.nombre);
                opcion.value = c.id;
                select.append(opcion);
            }

            if (id) {
                let p;
                try {
                    p = await api('/api/productos/' + id, { publico: true });
                } catch (error) {
                    nn.avisar('error', 'Ese producto no existe.');
                    location.replace('/admin-productos.html');
                    return;
                }
                form.elements.nombre.value = p.nombre;
                const categoria = categorias.find(c => c.clave === p.categoria);
                select.value = categoria ? categoria.id : '';
                form.elements.precio.value = p.precio;
                form.elements.existencias.value = p.existencias;
                form.elements.imagen.value = p.imagen;
                form.elements.descripcion.value = p.descripcion;
                vista.src = '/img/productos/' + encodeURIComponent(p.imagen);
                vista.hidden = !p.imagen;
            }
            form.hidden = false;

            const numero = valor => (valor.trim() === '' || isNaN(Number(valor)) ? null : Number(valor));
            alEnviar(form, async () => {
                nn.limpiarErrores(form);
                try {
                    await api(id ? '/api/productos/' + id : '/api/productos', {
                        method: id ? 'PUT' : 'POST',
                        body: {
                            nombre: form.elements.nombre.value,
                            descripcion: form.elements.descripcion.value,
                            imagen: form.elements.imagen.value,
                            categoriaId: numero(select.value),
                            precio: numero(form.elements.precio.value),
                            existencias: numero(form.elements.existencias.value)
                        }
                    });
                    nn.avisar('exito', 'Producto guardado');
                    location.href = '/admin-productos.html';
                } catch (error) {
                    if (error.status === 401) return;
                    if (error.status === 400 && nn.mostrarErrores(form, error.problema)) return;
                    nn.avisar('error', error.status === 404 ? 'Ese producto ya no existe.' : error.message);
                    location.href = '/admin-productos.html';
                }
            });
        },

        // ---------- Ventas ----------
        async 'admin-ventas'() {
            const ESTADOS = { PENDIENTE: 'Pendiente', ENVIADA: 'Enviada', ENTREGADA: 'Entregada', CANCELADA: 'Cancelada' };
            const METODOS = { CONTRA_ENTREGA: 'Efectivo contra entrega', TRANSFERENCIA: 'Transferencia (Nequi o banco)' };
            const [ventas, resumen] = await Promise.all([api('/api/admin/ventas'), api('/api/admin/resumen')]);

            campo('contador').textContent = '(' + ventas.length + ')';
            campo('total').textContent = pesos(resumen.ventas.totalVendido);
            campo('pendientes').textContent = resumen.ventas.pendientes;
            campo('pendientes-texto').textContent = plural(resumen.ventas.pendientes,
                'pedido pendiente por enviar', 'pedidos pendientes por enviar');
            campo('vacio').hidden = ventas.length > 0;
            document.querySelector('.admin-tabla').hidden = ventas.length === 0;

            const cuerpo = document.querySelector('tbody');
            for (const v of ventas) {
                const cancelada = v.estado === 'CANCELADA';
                const fila = el('tr', cancelada ? 'venta-cancelada' : null);

                const pedido = el('td');
                pedido.append(el('strong', null, '#' + v.id), el('br'), el('small', null, fecha(v.fecha, true)));

                const cliente = el('td');
                cliente.append(el('span', 'admin-nombre', v.cliente), el('br'), el('small', null, v.correo));

                const productos = el('td');
                const lista = el('ul', 'venta-productos');
                for (const d of v.detalles) lista.append(el('li', null, d.cantidad + ' × ' + d.nombre));
                productos.append(lista);

                const entrega = el('td', 'venta-entrega');
                entrega.append(el('span', null, v.direccion), el('br'),
                    el('small', null, 'Tel. ' + v.telefono + ' · ' + (METODOS[v.metodoPago] || v.metodoPago)));

                const estado = el('td');
                if (cancelada) {
                    estado.append(el('span', 'estado estado-cancelada', 'Cancelada'));
                } else {
                    const etiqueta = el('label', 'sr-solo', 'Estado del pedido ' + v.id);
                    etiqueta.htmlFor = 'estado-' + v.id;
                    const select = el('select');
                    select.name = 'estado';
                    select.id = 'estado-' + v.id;
                    for (const [clave, texto] of Object.entries(ESTADOS)) {
                        const opcion = el('option', null, texto);
                        opcion.value = clave;
                        opcion.selected = clave === v.estado;
                        select.append(opcion);
                    }
                    const form = formulario('/admin/ventas/' + v.id + '/estado', etiqueta, select,
                        boton('Guardar', 'boton boton-chico'));
                    form.className = 'venta-estado';
                    alEnviar(form, async () => {
                        try {
                            await api('/api/admin/ventas/' + v.id + '/estado', { method: 'PUT', body: { estado: select.value } });
                            recargarCon('exito', 'Pedido #' + v.id + ': ' + ESTADOS[select.value].toLowerCase() + '.');
                        } catch (error) {
                            falla(error, 'Ese pedido no existe.');
                        }
                    });
                    estado.append(form);
                }

                fila.append(pedido, cliente, productos, celda(pesos(v.total), 'venta-total'), entrega, estado);
                cuerpo.append(fila);
            }
        },

        // ---------- Mensajes de soporte ----------
        async 'admin-mensajes'() {
            const mensajes = await api('/api/admin/mensajes');
            campo('vacio').hidden = mensajes.length > 0;
            document.querySelector('.mensajes-tabla').hidden = mensajes.length === 0;

            const cuerpo = document.querySelector('tbody');
            for (const m of mensajes) {
                const fila = el('tr', m.leido ? '' : 'mensaje-nuevo');
                const acciones = el('td', 'mensaje-acciones');
                if (!m.leido) {
                    const leido = formulario('/admin/mensajes/' + m.id + '/leido', boton('Marcar como leído'));
                    alEnviar(leido, async () => {
                        try {
                            await api('/api/admin/mensajes/' + m.id + '/leido', { method: 'PUT' });
                            location.reload();
                        } catch (error) {
                            falla(error);
                        }
                    });
                    acciones.append(leido);
                }
                const borrar = formulario('/admin/mensajes/' + m.id + '/borrar',
                    boton('Borrar', null, '¿Seguro que quieres borrar?'));
                alEnviar(borrar, async () => {
                    try {
                        await api('/api/admin/mensajes/' + m.id, { method: 'DELETE' });
                        location.reload();
                    } catch (error) {
                        falla(error);
                    }
                });
                acciones.append(borrar);

                fila.append(celda(fecha(m.fecha, '24')), celda(m.nombre), celda(m.correo),
                    celda(m.mensaje, 'mensaje-texto'), celda(m.leido ? 'Leído' : 'Nuevo'), acciones);
                cuerpo.append(fila);
            }
        },

        // ---------- Opiniones ----------
        async 'admin-opiniones'() {
            const [opiniones, resumen] = await Promise.all([
                api('/api/opiniones', { publico: true }),
                api('/api/opiniones/resumen', { publico: true })
            ]);
            campo('contador').textContent = '(' + opiniones.length + ')';
            campo('promedio').textContent = Number(resumen.promedio).toFixed(1);
            document.querySelector('.admin-promedio').hidden = opiniones.length === 0;
            campo('vacio').hidden = opiniones.length > 0;
            document.querySelector('.admin-tabla').hidden = opiniones.length === 0;

            const cuerpo = document.querySelector('tbody');
            for (const o of opiniones) {
                const estrellas = celda('★'.repeat(o.estrellas), 'estrellas-admin');
                estrellas.title = o.estrellas + ' de 5';
                const borrar = formulario('/admin/opiniones/' + o.id + '/borrar',
                    boton('Borrar', 'boton boton-chico boton-peligro', '¿Seguro que quieres borrar?'));
                alEnviar(borrar, async () => {
                    try {
                        await api('/api/opiniones/' + o.id, { method: 'DELETE' });
                        recargarCon('exito', 'Opinión borrada');
                    } catch (error) {
                        falla(error);
                    }
                });
                const acciones = el('td', 'admin-acciones');
                acciones.append(borrar);
                const fila = el('tr');
                fila.append(celda(fecha(o.fecha)), celda(o.nombre, 'admin-nombre'), estrellas,
                    celda(o.comentario, 'opinion-comentario'), acciones);
                cuerpo.append(fila);
            }
        },

        // ---------- Personal ----------
        async 'admin-personal'() {
            const personal = await api('/api/admin/personal');
            campo('contador').textContent = '(' + personal.length + ')';
            const cuerpo = document.querySelector('tbody');
            for (const p of personal) {
                const nombre = el('td', 'admin-nombre');
                nombre.append(el('span', null, p.nombre));
                if (nn.usuario && p.correo === nn.usuario.correo) {
                    nombre.append(' ', el('span', 'etiqueta-tu', '(tú)'));
                }
                const fila = el('tr');
                fila.append(nombre, celda(p.correo), celda(fecha(p.fechaAlta)));
                cuerpo.append(fila);
            }
        }
    };

    const pagina = paginas[document.body.dataset.pagina];
    if (pagina) {
        pagina().catch(error => {
            if (error.status !== 401) nn.mostrarAviso('error', error.message);
        });
    }
});
