// Páginas de administración: pregunta antes de borrar.
// Sirve para cualquier botón con data-confirm="..." y para todo formulario que envíe a .../borrar.
// Lo cargan admin-productos, admin-mensajes y admin-opiniones.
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
