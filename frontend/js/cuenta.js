// Entrar, Crear cuenta y Ajustes.
//  - Entrar: POST /api/auth/login con { username, password } -> { accessToken, tokenType, expiresIn }.
//    El token queda en localStorage y se manda como "Authorization: Bearer ..." (ver comun.js).
//  - Crear cuenta: POST /api/auth/registro (después hay que entrar).
//  - Ajustes: GET /api/cuenta, PUT /api/cuenta/clave y Cerrar sesión (borrar el token).
document.addEventListener('DOMContentLoaded', () => {
    const nn = window.naturalnet;
    if (!nn || !nn.puedeVer) return;
    const pagina = document.body.dataset.pagina;

    if (pagina === 'login') {
        const form = document.querySelector('form.formulario');
        const correoGuardado = sessionStorage.getItem('naturalnet.correo');
        if (correoGuardado) {
            form.elements.correo.value = correoGuardado;
            sessionStorage.removeItem('naturalnet.correo');
        }
        form.addEventListener('submit', async evento => {
            evento.preventDefault();
            const boton = form.querySelector('button[type="submit"]');
            boton.disabled = true;
            try {
                const resultado = await nn.api('/api/auth/login', {
                    method: 'POST',
                    publico: true,
                    body: { username: form.elements.correo.value, password: form.elements.clave.value }
                });
                nn.guardarToken(resultado.accessToken);
                // Como el curso, se le pregunta al servidor quién entró en vez de leer el token.
                const yo = await nn.api('/api/auth/me');
                const siguiente = sessionStorage.getItem(nn.SIGUIENTE_KEY);
                sessionStorage.removeItem(nn.SIGUIENTE_KEY);
                const esAdmin = yo.roles.includes('ADMIN');
                location.replace(siguiente && siguiente.startsWith('/') && !siguiente.startsWith('//')
                    ? siguiente : esAdmin ? 'admin.html' : 'index.html');
            } catch (error) {
                boton.disabled = false;
                form.elements.clave.value = '';
                nn.mostrarAviso('error', error.status === 401 || error.status === 400
                    ? 'El correo o la clave no son correctos.' : error.message);
            }
        });
    }

    if (pagina === 'registro') {
        const form = document.querySelector('form.formulario');
        form.addEventListener('submit', async evento => {
            evento.preventDefault();
            const boton = form.querySelector('button[type="submit"]');
            boton.disabled = true;
            nn.limpiarErrores(form);
            try {
                const cuenta = await nn.api('/api/auth/registro', {
                    method: 'POST',
                    publico: true,
                    body: {
                        nombre: form.elements.nombre.value,
                        correo: form.elements.correo.value,
                        clave: form.elements.clave.value,
                        repetir: form.elements.repetir.value
                    }
                });
                nn.avisar('exito', 'Cuenta creada. Ya puedes entrar con tu correo y tu clave.');
                sessionStorage.setItem('naturalnet.correo', cuenta.correo);
                location.href = 'login.html';
            } catch (error) {
                boton.disabled = false;
                form.elements.clave.value = '';
                form.elements.repetir.value = '';
                if (!nn.mostrarErrores(form, error.problema)) {
                    alert(error.message);
                }
            }
        });
    }

    if (pagina === 'ajustes') {
        const campo = nombre => document.querySelector(`[data-campo="${nombre}"]`);
        nn.api('/api/cuenta').then(cuenta => {
            campo('nombre').textContent = cuenta.nombre;
            campo('correo').textContent = cuenta.correo;
            campo('tipo').textContent = cuenta.tipo === 'ADMIN' ? 'Administrador (personal)' : 'Cliente';
        }).catch(() => {});

        const formClave = document.querySelector('form[data-accion="clave"]');
        formClave.addEventListener('submit', async evento => {
            evento.preventDefault();
            const boton = formClave.querySelector('button[type="submit"]');
            boton.disabled = true;
            nn.limpiarErrores(formClave);
            try {
                await nn.api('/api/cuenta/clave', {
                    method: 'PUT',
                    body: {
                        actual: formClave.elements.actual.value,
                        nueva: formClave.elements.nueva.value,
                        repetir: formClave.elements.repetir.value
                    }
                });
                nn.avisar('exito', 'Clave cambiada.');
                location.reload();
            } catch (error) {
                boton.disabled = false;
                for (const nombre of ['actual', 'nueva', 'repetir']) formClave.elements[nombre].value = '';
                if (error.status !== 401 && !nn.mostrarErrores(formClave, error.problema)) {
                    alert(error.message);
                }
            }
        });

        document.querySelector('form[data-accion="salir"]').addEventListener('submit', evento => {
            evento.preventDefault();
            // El servidor no guarda sesiones: salir es borrar el token (y el carrito) de este navegador.
            nn.carrito.vaciar();
            localStorage.removeItem(nn.INVITADO_KEY);
            nn.salir('exito', 'Cerraste sesión.');
        });
    }
});
