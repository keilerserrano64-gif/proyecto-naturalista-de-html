// Formulario de Soporte: revisa los campos y los manda a POST /api/contacto (público).
const formulario = document.querySelector('.soporte .formulario');

if (formulario) {
    const nombre = formulario.elements.namedItem('nombre');
    const correo = formulario.elements.namedItem('correo');
    const mensaje = formulario.elements.namedItem('mensaje');
    const contador = document.querySelector('#contador-mensaje');
    const enviar = formulario.querySelector('button[type="submit"]');
    const formatoCorreo = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    function actualizarContador() {
        contador.textContent = mensaje.value.length + ' / ' + mensaje.maxLength;
    }

    function mostrarError(campo, error) {
        document.getElementById('error-' + campo.name).textContent = error;
        campo.setAttribute('aria-invalid', String(Boolean(error)));
    }

    for (const campo of [nombre, correo, mensaje]) {
        campo.addEventListener('input', () => mostrarError(campo, ''));
    }
    mensaje.addEventListener('input', actualizarContador);
    actualizarContador();

    formulario.addEventListener('submit', (evento) => {
        if (enviar.disabled) {
            evento.preventDefault();
            return;
        }

        const longitudNombre = nombre.value.trim().length;
        const longitudMensaje = mensaje.value.trim().length;
        const email = correo.value.trim();
        const errores = [
            [nombre, longitudNombre < 3 || longitudNombre > nombre.maxLength
                ? 'El nombre debe tener entre 3 y 80 caracteres.' : ''],
            [correo, !formatoCorreo.test(email) || email.length > correo.maxLength
                ? 'Escribe un correo válido de hasta 120 caracteres.' : ''],
            [mensaje, longitudMensaje < 10 || longitudMensaje > mensaje.maxLength
                ? 'El mensaje debe tener entre 10 y 500 caracteres.' : '']
        ];

        for (const [campo, error] of errores) {
            mostrarError(campo, error);
        }
        evento.preventDefault();
        const primerError = errores.find(([, error]) => error);
        if (primerError) {
            primerError[0].focus();
            return;
        }
        enviar.disabled = true;
        enviarMensaje();
    });

    async function enviarMensaje() {
        const nn = window.naturalnet;
        try {
            await nn.api('/api/contacto', {
                method: 'POST',
                publico: true,
                body: { nombre: nombre.value, correo: correo.value, mensaje: mensaje.value }
            });
            nn.avisar('exito', 'Mensaje enviado, te responderemos pronto');
            location.reload();
        } catch (error) {
            enviar.disabled = false;
            const errores = (error.problema && error.problema.errors) || {};
            for (const campo of [nombre, correo, mensaje]) {
                mostrarError(campo, [].concat(errores[campo.name] || []).join(' '));
            }
            if (!Object.keys(errores).length) {
                mostrarError(mensaje, error.message);
            }
        }
    }

    window.addEventListener('pageshow', () => {
        enviar.disabled = false;
        actualizarContador();
    });
}
