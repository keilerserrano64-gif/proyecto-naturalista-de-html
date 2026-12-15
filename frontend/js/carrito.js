// Botón "Agregar al carrito" (productos.html, index.html y producto.html).
// El carrito vive en este navegador (localStorage, ver comun.js): aquí se revisa el producto
// en la API pública (/api/productos/{id}) para no pasarse de las unidades que hay,
// se actualiza el número del carrito en el menú y se muestra un mensaje corto.
// "Comprar ahora" agrega y va directo a Finalizar compra.
const SOLO_CLIENTES = 'El carrito es para los clientes: el personal no hace compras.';

function unidadesTexto(cantidad) {
    return cantidad === 1 ? '1 unidad' : cantidad + ' unidades';
}

// Las mismas reglas que tenía CarritoService en Java. Devuelve { mensaje, ok }.
async function agregarAlCarrito(productoId, cantidad) {
    const { api, carrito, usuario } = window.naturalnet;
    if (usuario && usuario.admin) {
        return { ok: false, mensaje: SOLO_CLIENTES };
    }
    let producto;
    try {
        producto = await api('/api/productos/' + productoId, { publico: true });
    } catch (error) {
        return { ok: false, mensaje: error.status === 404 ? 'Ese producto ya no existe.' : error.message };
    }
    if (producto.existencias <= 0) {
        return { ok: false, mensaje: producto.nombre + ' está agotado.' };
    }
    const tope = carrito.tope(producto);
    const yaTiene = carrito.cantidadDe(producto.id);
    if (yaTiene >= tope) {
        return { ok: false, mensaje: 'Ya tienes en el carrito ' + unidadesTexto(tope) + ' de '
                + producto.nombre + ', el máximo que se puede pedir.' };
    }
    const pedida = yaTiene + Math.max(1, cantidad || 1);
    carrito.poner(producto.id, Math.min(pedida, tope));
    if (pedida > tope) {
        return { ok: true, mensaje: 'Solo se pueden pedir ' + unidadesTexto(tope) + ' de ' + producto.nombre
                + '; quedaron esas en tu carrito.' };
    }
    return { ok: true, mensaje: producto.nombre + ' se agregó al carrito.' };
}

document.addEventListener('submit', async evento => {
    const form = evento.target;
    if (!form.classList || !form.classList.contains('form-agregar')) {
        return;
    }
    evento.preventDefault();

    const comprarAhora = evento.submitter && evento.submitter.name === 'siguiente';
    const boton = comprarAhora ? evento.submitter : form.querySelector('button');
    const textoOriginal = boton.textContent;
    boton.disabled = true;

    const productoId = Number(form.elements.productoId.value);
    const campoCantidad = form.elements.cantidad;
    const cantidad = campoCantidad ? Number(campoCantidad.value) : 1;
    try {
        const resultado = await agregarAlCarrito(productoId, cantidad);
        if (comprarAhora) {
            // Agrega y va a Finalizar compra (sin cuenta, primero pide entrar).
            if (resultado.ok || window.naturalnet.carrito.cantidadDe(productoId) > 0) {
                location.href = '/compra.html';
                return;
            }
            mostrarMensaje(resultado.mensaje, true);
            return;
        }
        actualizarNumero(window.naturalnet.carrito.unidades());
        mostrarMensaje(resultado.mensaje, !resultado.ok);
        if (resultado.ok) {
            boton.textContent = '✓ Agregado';
            setTimeout(() => { boton.textContent = textoOriginal; }, 1500);
        }
    } finally {
        boton.disabled = false;
    }
});

function actualizarNumero(unidades) {
    const numero = document.querySelector('.carrito-numero');
    if (numero && typeof unidades === 'number') {
        numero.textContent = unidades;
        numero.classList.toggle('vacio', unidades === 0);
        numero.classList.remove('salta');
        void numero.offsetWidth; // reinicia la animación
        numero.classList.add('salta');
    }
}

// Mensaje flotante abajo de la pantalla, con enlace al carrito. Se va solo a los 4 segundos.
function mostrarMensaje(texto, esError) {
    let caja = document.getElementById('mensaje-carrito');
    if (!caja) {
        caja = document.createElement('div');
        caja.id = 'mensaje-carrito';
        caja.setAttribute('role', 'status');
        caja.setAttribute('aria-live', 'polite');
        document.body.append(caja);
    }
    caja.className = esError ? 'error' : '';
    caja.replaceChildren(texto + ' ');

    const enlaceCarrito = document.querySelector('.navbar-carrito');
    if (!esError && enlaceCarrito) {
        const ver = document.createElement('a');
        ver.href = enlaceCarrito.href;
        ver.textContent = 'Ver carrito';
        caja.append(ver);
    }
    caja.classList.add('visible');
    clearTimeout(mostrarMensaje.espera);
    mostrarMensaje.espera = setTimeout(() => caja.classList.remove('visible'), 4000);
}
