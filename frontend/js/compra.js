// Finalizar compra (/compra): solo clientes (lo revisa comun.js).
// Manda los productos del carrito con la dirección, el teléfono y la forma de pago a
// POST /api/ventas con el token. Los precios los pone el servidor.
document.addEventListener('DOMContentLoaded', async () => {
    const nn = window.naturalnet;
    const main = document.querySelector('main.tienda');
    if (!nn || !nn.puedeVer || !main) return;

    const form = main.querySelector('form.compra-form');
    const revisa = main.querySelector('[data-campo="revisa"]');

    function alCarrito(texto) {
        nn.avisar('error', texto);
        location.replace('/carrito.html');
    }

    let productos;
    try {
        productos = await nn.api('/api/productos', { publico: true });
    } catch (error) {
        alCarrito(error.message);
        return;
    }
    const porId = new Map(productos.map(p => [p.id, p]));
    const lineas = nn.carrito.leer().filter(l => porId.has(l.productoId));
    if (lineas.length === 0) {
        alCarrito('Tu carrito está vacío.');
        return;
    }
    if (lineas.some(l => l.cantidad > porId.get(l.productoId).existencias)) {
        alCarrito('Algunos productos ya no tienen las unidades que pediste. Cambia la cantidad para seguir.');
        return;
    }

    const resumen = main.querySelector('.resumen-lineas');
    let total = 0;
    for (const l of lineas) {
        const producto = porId.get(l.productoId);
        const li = nn.el('li');
        li.append(nn.el('span', null, l.cantidad + ' × ' + producto.nombre),
            nn.el('span', null, nn.pesos(producto.precio * l.cantidad)));
        resumen.append(li);
        total += producto.precio * l.cantidad;
    }
    main.querySelector('[data-campo="total"]').textContent = nn.pesos(total);
    main.hidden = false;

    form.addEventListener('submit', async evento => {
        evento.preventDefault();
        const boton = form.querySelector('button[type="submit"]');
        boton.disabled = true;
        nn.limpiarErrores(form);
        revisa.hidden = true;
        const metodo = form.querySelector('input[name="metodoPago"]:checked');
        try {
            const venta = await nn.api('/api/ventas', {
                method: 'POST',
                body: {
                    direccion: form.elements.direccion.value,
                    telefono: form.elements.telefono.value,
                    metodoPago: metodo ? metodo.value : null,
                    productos: nn.carrito.leer()
                }
            });
            nn.carrito.vaciar();
            nn.avisar('exito', '¡Gracias por tu compra! Tu pedido #' + venta.id + ' quedó registrado.');
            sessionStorage.setItem('naturalnet.pedidoNuevo', String(venta.id));
            location.href = '/compras.html';
        } catch (error) {
            boton.disabled = false;
            if (error.status === 400 && nn.mostrarErrores(form, error.problema)) {
                revisa.hidden = false;
                return;
            }
            if (error.status !== 401) {
                alCarrito(error.message);
            }
        }
    });
});
