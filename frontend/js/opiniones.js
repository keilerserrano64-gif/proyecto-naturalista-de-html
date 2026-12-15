(() => {
    "use strict";

    const MAX_COMENTARIO = 300;

    function inicializarOpiniones() {
        const form =
            document.querySelector("form[data-opinion-form]") ||
            document.querySelector("#form-opinion, #opinion-form, form.opinion-form") ||
            document.querySelector("main form") ||
            document.querySelector("form");

        if (!form) return;

        const radios = Array.from(
            form.querySelectorAll('input[type="radio"][name="estrellas"]')
        ).sort((a, b) => Number(a.value) - Number(b.value));

        const textarea =
            form.querySelector("textarea[name='comentario'], textarea[name='opinion'], textarea[name='mensaje']") ||
            form.querySelector("textarea");

        const textoEstrellas =
            form.querySelector("[data-estrellas-texto], #texto-estrellas, .texto-estrellas") ||
            crearElementoEstado("span", "texto-estrellas", "");

        const contador =
            form.querySelector("[data-contador-comentario], #contador-comentario, .contador-comentario") ||
            crearElementoEstado("small", "contador-comentario", `0 / ${MAX_COMENTARIO}`);

        const contenedorError =
            form.querySelector("[data-error-opinion], #error-opinion, .error-opinion, [role='alert']") ||
            crearElementoEstado("div", "error-opinion", "");

        // Si los elementos auxiliares no existían en el HTML, los insertamos en lugares lógicos
        if (radios.length > 0 && !textoEstrellas.parentElement) {
            const grupoEstrellas = radios[0].closest("div, fieldset, p") || form;
            grupoEstrellas.appendChild(textoEstrellas);
        }

        if (textarea && !contador.parentElement) {
            textarea.insertAdjacentElement("afterend", contador);
        }

        if (!contenedorError.parentElement) {
            const botonEnviar = form.querySelector('button[type="submit"], input[type="submit"]');
            if (botonEnviar) {
                botonEnviar.insertAdjacentElement("beforebegin", contenedorError);
            } else {
                form.appendChild(contenedorError);
            }
        }

        contenedorError.setAttribute("role", "alert");

        function obtenerLabelDeRadio(radio) {
            if (!radio) return null;
            if (radio.id) {
                const porFor = form.querySelector(`label[for="${CSS.escape(radio.id)}"]`) ||
                    document.querySelector(`label[for="${CSS.escape(radio.id)}"]`);
                if (porFor) return porFor;
            }
            return radio.closest("label") || radio.nextElementSibling;
        }

        function obtenerValorSeleccionado() {
            const marcado = radios.find((r) => r.checked);
            return marcado ? Number(marcado.value) : 0;
        }

        function pintarEstrellas(valorActivo, esHover = false) {
            radios.forEach((radio) => {
                const valor = Number(radio.value);
                const label = obtenerLabelDeRadio(radio);
                if (!label) return;

                const iluminada = valorActivo > 0 && valor <= valorActivo;
                label.classList.toggle("iluminada", iluminada);
                label.classList.toggle("hover", esHover && iluminada);
                label.classList.toggle("seleccionada", !esHover && iluminada);
            });
        }

        function actualizarTextoEstrellas(valor) {
            if (valor >= 1 && valor <= 5) {
                textoEstrellas.textContent = `${valor} de 5`;
            } else {
                textoEstrellas.textContent = "";
            }
        }

        function actualizarContador() {
            if (!textarea) return;
            const longitud = textarea.value.length;
            contador.textContent = `${longitud} / ${MAX_COMENTARIO}`;
            contador.classList.toggle("limite-excedido", longitud > MAX_COMENTARIO);
        }

        function mostrarError(mensaje) {
            contenedorError.textContent = mensaje;
            contenedorError.style.display = mensaje ? "" : "none";
            contenedorError.classList.toggle("visible", Boolean(mensaje));
        }

        // Configurar eventos en cada estrella
        radios.forEach((radio) => {
            const valor = Number(radio.value);
            const label = obtenerLabelDeRadio(radio);

            radio.addEventListener("change", () => {
                pintarEstrellas(valor, false);
                actualizarTextoEstrellas(valor);
                if (obtenerValorSeleccionado() > 0 && textarea && textarea.value.trim() !== "") {
                    mostrarError("");
                }
            });

            if (label) {
                label.addEventListener("mouseenter", () => {
                    pintarEstrellas(valor, true);
                });

                label.addEventListener("mouseleave", () => {
                    pintarEstrellas(obtenerValorSeleccionado(), false);
                });

                label.addEventListener("click", () => {
                    radio.checked = true;
                    pintarEstrellas(valor, false);
                    actualizarTextoEstrellas(valor);
                });
            }
        });

        const contenedorEstrellas =
            form.querySelector("[data-estrellas], .estrellas, .rating") ||
            (radios[0] ? radios[0].parentElement : null);

        if (contenedorEstrellas) {
            contenedorEstrellas.addEventListener("mouseleave", () => {
                pintarEstrellas(obtenerValorSeleccionado(), false);
            });
        }

        // Configurar contador del comentario
        if (textarea) {
            if (!textarea.hasAttribute("maxlength")) {
                textarea.setAttribute("maxlength", String(MAX_COMENTARIO));
            }
            textarea.addEventListener("input", () => {
                actualizarContador();
                if (textarea.value.trim() !== "" && obtenerValorSeleccionado() > 0) {
                    mostrarError("");
                }
            });
        }

        // Validación al enviar
        form.addEventListener("submit", (event) => {
            const estrellas = obtenerValorSeleccionado();
            const comentario = textarea ? textarea.value.trim() : "";

            if (estrellas < 1 || estrellas > 5) {
                event.preventDefault();
                mostrarError("Selecciona una calificación de 1 a 5 estrellas antes de enviar.");
                if (radios[0]) {
                    const primerLabel = obtenerLabelDeRadio(radios[0]);
                    (primerLabel || radios[0]).focus();
                }
                return;
            }

            if (!comentario) {
                event.preventDefault();
                mostrarError("Escribe un comentario antes de enviar tu opinión.");
                if (textarea) {
                    textarea.focus();
                }
                return;
            }

            if (comentario.length > MAX_COMENTARIO) {
                event.preventDefault();
                mostrarError(`El comentario no puede superar los ${MAX_COMENTARIO} caracteres.`);
                if (textarea) {
                    textarea.focus();
                }
                return;
            }

            mostrarError("");
        });

        // Estado inicial
        const inicial = obtenerValorSeleccionado();
        pintarEstrellas(inicial, false);
        actualizarTextoEstrellas(inicial);
        actualizarContador();
        mostrarError("");
    }

    function crearElementoEstado(tag, className, texto) {
        const el = document.createElement(tag);
        el.className = className;
        el.textContent = texto;
        return el;
    }

    // Pide a Java el promedio y la cantidad (/api/opiniones/resumen) y los pone en pantalla.
    async function actualizarResumen() {
        const promedio = document.querySelector("[data-promedio]");
        const cantidad = document.querySelector("[data-cantidad]");
        const cantidadTexto = document.querySelector("[data-cantidad-texto]");
        if (!promedio || !cantidad) return;

        try {
            const resumen = await window.naturalnet.api("/api/opiniones/resumen", { publico: true });
            promedio.textContent = Number(resumen.promedio).toFixed(1);
            cantidad.textContent = resumen.cantidad;
            if (cantidadTexto) {
                cantidadTexto.textContent = resumen.cantidad === 1 ? "opinión" : "opiniones";
            }
        } catch (error) {
            // Sin conexión con el servidor: no se cambia nada.
        }
    }

    // ---------- Tu perfil con la API (el token lo pone comun.js) ----------

    // Nombre y tipo de cuenta (GET /api/cuenta); el nombre también llena el formulario.
    async function pintarPerfil() {
        const nn = window.naturalnet;
        try {
            const cuenta = await nn.api("/api/cuenta");
            const nombre = document.querySelector('[data-campo="nombre"]');
            const tipo = document.querySelector('[data-campo="tipo"]');
            if (nombre) nombre.textContent = cuenta.nombre;
            if (tipo) {
                tipo.textContent = (cuenta.tipo === "ADMIN" ? "Administrador" : "Cliente")
                    + " de Naturalnet • Miembro desde " + String(cuenta.desde).slice(0, 4);
            }
            const campoNombre = document.querySelector('#opinar input[name="nombre"]');
            if (campoNombre && !campoNombre.value) campoNombre.value = cuenta.nombre;
            ponerFoto(cuenta.foto);
        } catch (error) {
            // 401: comun.js ya manda a Entrar.
        }
    }

    // ---------- Foto de perfil ----------

    const SIN_FOTO = "img/iconos/sin-foto.svg";
    const LADO_FOTO = 256;                       // la foto se guarda cuadrada de 256×256
    const MAXIMO_ARCHIVO = 15 * 1024 * 1024;     // fotos del celular de hasta 15 MB

    // Muestra la foto de la cuenta o la silueta gris si no tiene.
    function ponerFoto(foto) {
        const imagen = document.querySelector("[data-foto-perfil]");
        if (imagen) imagen.src = foto || SIN_FOTO;
        const quitar = document.querySelector(".perfil-foto-quitar");
        if (quitar) quitar.hidden = !foto;
    }

    function avisoFoto(tipo, texto) {
        const caja = document.querySelector("[data-foto-aviso]");
        if (!caja) return;
        caja.textContent = texto || "";
        caja.classList.toggle("error", tipo === "error");
        caja.hidden = !texto;
    }

    // Recorta la imagen al centro (cuadrada) y la reduce a 256×256 en JPG: pesa unos pocos KB.
    function reducirFoto(archivo) {
        return new Promise((resolver, rechazar) => {
            const url = URL.createObjectURL(archivo);
            const imagen = new Image();
            imagen.onload = () => {
                const lado = Math.min(imagen.naturalWidth, imagen.naturalHeight);
                const lienzo = document.createElement("canvas");
                lienzo.width = LADO_FOTO;
                lienzo.height = LADO_FOTO;
                const dibujo = lienzo.getContext("2d");
                dibujo.fillStyle = "#ffffff";            // fondo blanco para PNG transparentes
                dibujo.fillRect(0, 0, LADO_FOTO, LADO_FOTO);
                dibujo.drawImage(imagen, (imagen.naturalWidth - lado) / 2, (imagen.naturalHeight - lado) / 2,
                    lado, lado, 0, 0, LADO_FOTO, LADO_FOTO);
                URL.revokeObjectURL(url);
                resolver(lienzo.toDataURL("image/jpeg", 0.85));
            };
            imagen.onerror = () => {
                URL.revokeObjectURL(url);
                rechazar(new Error("No se pudo leer esa imagen. Prueba con otra foto JPG o PNG."));
            };
            imagen.src = url;
        });
    }

    // Al presionar la foto se abre el selector de archivos (es un <label> con un <input type="file">).
    function cambiarFotoConLaApi() {
        const nn = window.naturalnet;
        const entrada = document.querySelector("[data-elegir-foto]");
        const marco = document.querySelector(".perfil-foto");
        if (!entrada || !marco) return;

        entrada.addEventListener("change", async () => {
            const archivo = entrada.files && entrada.files[0];
            entrada.value = "";                      // así se puede volver a elegir la misma foto
            if (!archivo) return;
            if (!/^image\/(jpeg|png|webp)$/.test(archivo.type)) {
                avisoFoto("error", "Elige una imagen JPG, PNG o WebP.");
                return;
            }
            if (archivo.size > MAXIMO_ARCHIVO) {
                avisoFoto("error", "La imagen pesa más de 15 MB. Elige una más liviana.");
                return;
            }
            marco.classList.add("cargando");
            avisoFoto("exito", "Guardando tu foto...");
            try {
                const foto = await reducirFoto(archivo);
                await nn.api("/api/cuenta/foto", { method: "PUT", body: { foto } });
                ponerFoto(foto);
                avisoFoto("exito", "Foto de perfil actualizada.");
            } catch (error) {
                const errores = error.problema && error.problema.errors;
                if (error.status !== 401) avisoFoto("error", (errores && errores.foto && errores.foto[0]) || error.message);
            } finally {
                marco.classList.remove("cargando");
            }
        });

        const quitar = document.querySelector("[data-quitar-foto]");
        if (quitar) {
            quitar.addEventListener("click", async () => {
                quitar.disabled = true;
                try {
                    await nn.api("/api/cuenta/foto", { method: "DELETE" });
                    ponerFoto(null);
                    avisoFoto("exito", "Quitaste tu foto de perfil.");
                } catch (error) {
                    if (error.status !== 401) avisoFoto("error", error.message);
                } finally {
                    quitar.disabled = false;
                }
            });
        }
    }

    // Lista de opiniones (GET /api/opiniones).
    async function pintarOpiniones() {
        const nn = window.naturalnet;
        const lista = document.querySelector(".lista-opiniones");
        if (!lista) return;
        try {
            const opiniones = await nn.api("/api/opiniones", { publico: true });
            lista.replaceChildren();
            if (opiniones.length === 0) {
                lista.append(nn.el("p", null, "Todavía no hay opiniones. ¡Sé el primero en opinar!"));
            }
            for (const o of opiniones) {
                const articulo = nn.el("article", "opinion");
                const cabecera = nn.el("div", "opinion-cabecera");
                const estrellas = nn.el("span", "estrellas", "★".repeat(o.estrellas));
                estrellas.title = o.estrellas + " de 5";
                estrellas.setAttribute("aria-label", o.estrellas + " de 5 estrellas");
                cabecera.append(nn.el("strong", null, o.nombre), estrellas);
                articulo.append(cabecera, nn.el("p", null, o.comentario), nn.el("small", null, nn.fecha(o.fecha)));
                lista.append(articulo);
            }
        } catch (error) {
            // Sin conexión: se queda vacía.
        }
    }

    // Publicar: POST /api/opiniones con el token. opiniones.js ya revisó estrellas y comentario.
    function publicarConLaApi() {
        const nn = window.naturalnet;
        const form = document.querySelector("#opinar form");
        if (!form) return;
        // Se escucha en document para correr después de la revisión de arriba (que escucha en el form).
        document.addEventListener("submit", async (evento) => {
            if (evento.target !== form || evento.defaultPrevented) return;
            evento.preventDefault();
            const boton = form.querySelector('button[type="submit"]');
            boton.disabled = true;
            nn.limpiarErrores(form);
            const marcada = form.querySelector('input[name="estrellas"]:checked');
            try {
                await nn.api("/api/opiniones", {
                    method: "POST",
                    body: {
                        nombre: form.elements.nombre.value,
                        estrellas: marcada ? Number(marcada.value) : null,
                        comentario: form.elements.comentario.value
                    }
                });
                nn.avisar("exito", "Gracias por tu opinión");
                history.replaceState(null, "", "da-tu-opinion.html#opinar");
                location.reload();
            } catch (error) {
                boton.disabled = false;
                if (error.status !== 401 && !nn.mostrarErrores(form, error.problema)) {
                    const caja = form.querySelector("[data-error-opinion]");
                    if (caja) caja.textContent = error.message;
                }
            }
        });
    }

    function iniciar() {
        if (!window.naturalnet || !window.naturalnet.puedeVer) return;
        inicializarOpiniones();
        actualizarResumen();
        pintarPerfil();
        cambiarFotoConLaApi();
        pintarOpiniones();
        publicarConLaApi();
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", iniciar);
    } else {
        iniciar();
    }
})();