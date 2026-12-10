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
        const primerError = errores.find(([, error]) => error);
        if (primerError) {
            evento.preventDefault();
            primerError[0].focus();
            return;
        }
        enviar.disabled = true;
    });

    window.addEventListener('pageshow', () => {
        enviar.disabled = false;
        actualizarContador();
    });
}
