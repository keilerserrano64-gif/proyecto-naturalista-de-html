const reloj = document.querySelector('#reloj-admin');

if (reloj) {
    const formato = new Intl.DateTimeFormat('es-CO', {
        timeZone: 'America/Bogota',
        dateStyle: 'full',
        timeStyle: 'medium'
    });

    function actualizarReloj() {
        const ahora = new Date();
        reloj.dateTime = ahora.toISOString();
        reloj.textContent = formato.format(ahora);
    }

    actualizarReloj();
    setInterval(actualizarReloj, 1000);
}

function abrirSeccionEnlazada() {
    const seccionesPorRuta = {
        '/admin/inventario': 'inventario',
        '/admin/productos': 'agregar'
    };
    const id = window.location.hash.slice(1) || seccionesPorRuta[window.location.pathname];
    const seccion = id ? document.getElementById(id) : null;
    if (seccion instanceof HTMLDetailsElement) {
        seccion.open = true;
        if (window.location.hash) {
            seccion.scrollIntoView({ block: 'nearest' });
        }
    }
}

abrirSeccionEnlazada();
window.addEventListener('hashchange', abrirSeccionEnlazada);
