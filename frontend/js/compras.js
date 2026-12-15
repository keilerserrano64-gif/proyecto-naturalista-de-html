// Mis compras (/compras): los pedidos del cliente del token (GET /api/ventas/mias).
// Un pedido pendiente se puede cancelar (PUT /api/ventas/{id}/cancelar).
document.addEventListener('DOMContentLoaded', async () => {
    const nn = window.naturalnet;
    const main = document.querySelector('main.tienda');
    if (!nn || !nn.puedeVer || !main) return;

    const ESTADOS = { PENDIENTE: 'Pendiente', ENVIADA: 'Enviada', ENTREGADA: 'Entregada', CANCELADA: 'Cancelada' };
    const METODOS = { CONTRA_ENTREGA: 'Efectivo contra entrega', TRANSFERENCIA: 'Transferencia (Nequi o banco)' };
    const nuevo = Number(sessionStorage.getItem('naturalnet.pedidoNuevo'));
    sessionStorage.removeItem('naturalnet.pedidoNuevo');

    function fila(texto, valor, clase) {
        const p = nn.el('p', clase);
        p.append(nn.el('span', null, texto), valor);
        return p;
    }

    function pedido(v) {
        const articulo = nn.el('article', 'pedido' + (v.id === nuevo ? ' pedido-nuevo' : ''));
        articulo.id = 'pedido-' + v.id;

        const encabezado = nn.el('header', 'pedido-encabezado');
        const hora = nn.el('time', null, nn.fecha(v.fecha, true));
        hora.dateTime = v.fecha;
        encabezado.append(nn.el('h2', null, 'Pedido #' + v.id),
            nn.el('span', 'estado estado-' + v.estado.toLowerCase(), ESTADOS[v.estado] || v.estado), hora);

        const lista = nn.el('ul', 'resumen-lineas');
        for (const d of v.detalles) {
            const li = nn.el('li');
            li.append(nn.el('span', null, d.cantidad + ' × ' + d.nombre), nn.el('span', null, nn.pesos(d.subtotal)));
            lista.append(li);
        }

        const datos = nn.el('p', 'pedido-datos');
        datos.append(nn.el('span', null, 'Entrega: ' + v.direccion + ' · Tel. ' + v.telefono), nn.el('br'),
            nn.el('span', null, 'Pago: ' + (METODOS[v.metodoPago] || v.metodoPago)));

        articulo.append(encabezado, lista, fila('Total', nn.el('strong', null, nn.pesos(v.total)), 'fila total'), datos);

        if (v.estado === 'PENDIENTE') {
            const form = nn.el('form');
            form.method = 'post';
            form.action = '/compras/' + v.id + '/cancelar';
            const boton = nn.el('button', 'boton-texto peligro', 'Cancelar pedido');
            boton.type = 'submit';
            form.append(boton);
            form.addEventListener('submit', async evento => {
                evento.preventDefault();
                if (!confirm('¿Seguro que quieres cancelar este pedido?')) return;
                try {
                    await nn.api('/api/ventas/' + v.id + '/cancelar', { method: 'PUT' });
                    nn.avisar('exito', 'Cancelaste el pedido #' + v.id + '.');
                } catch (error) {
                    if (error.status === 401) return;
                    nn.avisar('error', error.status === 404 ? 'Ese pedido no existe.' : error.message);
                }
                location.reload();
            });
            articulo.append(form);
        }
        return articulo;
    }

    try {
        const compras = await nn.api('/api/ventas/mias');
        main.querySelector('.carrito-vacio').hidden = compras.length > 0;
        for (const v of compras) {
            main.append(pedido(v));
        }
    } catch (error) {
        if (error.status !== 401) nn.mostrarAviso('error', error.message);
    }
});
