// JavaScript común a todas las páginas (se carga primero en cada una).
//
// Este frontend se abre con Live Server (http://127.0.0.1:5500) y llama al backend
// Spring Boot en API_BASE_URL, como el frontend de la sesión 09 del curso (CORS).
//
// Inicio de sesión con JWT, como en las sesiones 08 y 09 del curso:
//  - POST /api/auth/login devuelve { accessToken, tokenType: "Bearer", expiresIn }.
//  - El token se guarda en localStorage y se manda en cada petición protegida:
//      Authorization: Bearer <token>
//  - Si la API responde 401, el token no sirve (venció o es falso): se borra y se pide entrar otra vez.
//  - Cerrar sesión = borrar el token del navegador (el servidor no guarda sesiones).
//
// También: quién puede ver cada página (<body data-acceso="...">), los enlaces del menú según la
// cuenta, los avisos que pasan de una página a otra, el carrito (en localStorage) y formatos.
(() => {
    "use strict";

    // Dirección del backend (carpeta backend/, server.port=8081).
    const API_BASE_URL = "http://localhost:8081";
    const TOKEN_KEY = "naturalnet.accessToken";
    const INVITADO_KEY = "naturalnet.invitado";
    const CARRITO_KEY = "naturalnet.carrito";
    const AVISO_KEY = "naturalnet.aviso";
    const SIGUIENTE_KEY = "naturalnet.siguiente";
    const SESION_VENCIDA = "Tu sesión no es válida o expiró. Inicia sesión nuevamente.";
    const MAXIMO_POR_PRODUCTO = 20;

    // ---------- Token ----------

    // Lee el contenido del JWT solo para pintar el menú sin esperar. No es una verificación:
    // quien decide es el servidor, y la página lo confirma con GET /api/auth/me.
    function leerToken() {
        const token = localStorage.getItem(TOKEN_KEY);
        if (!token) return null;
        try {
            const parte = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
            const datos = JSON.parse(decodeURIComponent(escape(atob(parte))));
            if (!datos.exp || datos.exp * 1000 <= Date.now()) {
                localStorage.removeItem(TOKEN_KEY);
                avisar("error", SESION_VENCIDA);
                return null;
            }
            const roles = Array.isArray(datos.roles) ? datos.roles : [];
            return { token, correo: datos.sub, roles, admin: roles.includes("ADMIN"), vence: datos.exp * 1000 };
        } catch (error) {
            localStorage.removeItem(TOKEN_KEY);
            return null;
        }
    }

    const usuario = leerToken();
    const invitado = localStorage.getItem(INVITADO_KEY) === "si";

    function guardarToken(accessToken) {
        localStorage.setItem(TOKEN_KEY, accessToken);
    }

    // Cerrar sesión (o sesión vencida): se borra el token y se va a Entrar.
    function salir(tipo, mensaje, volverAqui) {
        localStorage.removeItem(TOKEN_KEY);
        if (volverAqui) {
            sessionStorage.setItem(SIGUIENTE_KEY, location.pathname + location.search);
        }
        if (mensaje) avisar(tipo, mensaje);
        location.replace("login.html");
    }

    // ---------- API ----------

    class ErrorApi extends Error {
        constructor(status, problema) {
            super((problema && problema.detail) || "No se pudo completar la operación. Intenta nuevamente.");
            this.status = status;
            this.problema = problema || {};
        }
    }

    // fetch a la API. Con opciones.publico = true no manda el token (catálogo, opiniones...).
    // El cuerpo se manda como JSON. Devuelve el JSON, o null si la respuesta es 204.
    // Si falla, lanza ErrorApi con el ProblemDetail (detail y, si hay, errors por campo).
    async function api(ruta, opciones = {}) {
        const { publico, body, ...resto } = opciones;
        const headers = new Headers(resto.headers || {});
        headers.set("Accept", "application/json");
        const pedido = { ...resto, headers };
        if (body !== undefined) {
            headers.set("Content-Type", "application/json");
            pedido.body = JSON.stringify(body);
        }
        const token = publico ? null : localStorage.getItem(TOKEN_KEY);
        if (token) headers.set("Authorization", "Bearer " + token);

        let respuesta;
        try {
            respuesta = await fetch(API_BASE_URL + ruta, pedido);
        } catch (error) {
            throw new ErrorApi(0, { detail: "No hay conexión con la API. Comprueba que Spring Boot esté ejecutándose." });
        }
        if (respuesta.status === 401 && token) {
            salir("error", SESION_VENCIDA, true);
            throw new ErrorApi(401, { detail: SESION_VENCIDA });
        }
        if (respuesta.status === 204) return null;
        const tipo = respuesta.headers.get("Content-Type") || "";
        const datos = tipo.includes("json") ? await respuesta.json() : null;
        if (!respuesta.ok) throw new ErrorApi(respuesta.status, datos);
        return datos;
    }

    // ---------- Avisos que pasan de una página a otra ----------

    function avisar(tipo, texto) {
        sessionStorage.setItem(AVISO_KEY, JSON.stringify({ tipo, texto }));
    }

    // Pone el texto en <... data-aviso="exito|error" hidden> y lo muestra.
    function mostrarAviso(tipo, texto) {
        for (const caja of document.querySelectorAll("[data-aviso]")) {
            if (caja.dataset.aviso === tipo) {
                caja.textContent = texto;
                caja.hidden = !texto;
            } else {
                caja.hidden = true;
            }
        }
    }

    function avisoPendiente() {
        const guardado = sessionStorage.getItem(AVISO_KEY);
        if (!guardado) return;
        sessionStorage.removeItem(AVISO_KEY);
        try {
            const { tipo, texto } = JSON.parse(guardado);
            mostrarAviso(tipo, texto);
        } catch (error) {
            // Aviso dañado: se ignora.
        }
    }

    // ---------- Errores de los formularios (ProblemDetail con "errors") ----------

    function limpiarErrores(form) {
        for (const span of form.querySelectorAll("[data-error]")) {
            span.textContent = "";
            span.hidden = true;
        }
    }

    // Pone cada mensaje en <span data-error="campo">. Devuelve true si mostró alguno.
    function mostrarErrores(form, problema) {
        limpiarErrores(form);
        const errores = (problema && problema.errors) || {};
        let alguno = false;
        for (const [campo, mensajes] of Object.entries(errores)) {
            const span = form.querySelector(`[data-error="${CSS.escape(campo)}"]`);
            if (!span) continue;
            span.textContent = [].concat(mensajes).join(" ");
            span.hidden = false;
            alguno = true;
        }
        return alguno;
    }

    // ---------- Carrito (vive en este navegador: localStorage) ----------

    const carrito = {
        leer() {
            try {
                const lista = JSON.parse(localStorage.getItem(CARRITO_KEY) || "[]");
                return Array.isArray(lista)
                    ? lista.filter(l => Number.isInteger(l.productoId) && Number.isInteger(l.cantidad) && l.cantidad > 0)
                    : [];
            } catch (error) {
                return [];
            }
        },
        guardar(lista) {
            localStorage.setItem(CARRITO_KEY, JSON.stringify(lista));
            pintarNumeroCarrito();
        },
        cantidadDe(productoId) {
            const linea = this.leer().find(l => l.productoId === productoId);
            return linea ? linea.cantidad : 0;
        },
        poner(productoId, cantidad) {
            const lista = this.leer();
            const linea = lista.find(l => l.productoId === productoId);
            if (cantidad <= 0) {
                this.guardar(lista.filter(l => l.productoId !== productoId));
            } else if (linea) {
                linea.cantidad = cantidad;
                this.guardar(lista);
            } else {
                lista.push({ productoId, cantidad });
                this.guardar(lista);
            }
        },
        quitar(productoId) {
            this.poner(productoId, 0);
        },
        vaciar() {
            localStorage.removeItem(CARRITO_KEY);
            pintarNumeroCarrito();
        },
        unidades() {
            return this.leer().reduce((suma, l) => suma + l.cantidad, 0);
        },
        // Máximo que se puede pedir de un producto: 20, o menos si no hay tantas unidades.
        tope(producto) {
            return Math.min(MAXIMO_POR_PRODUCTO, producto.existencias);
        }
    };

    function pintarNumeroCarrito() {
        const unidades = carrito.unidades();
        for (const numero of document.querySelectorAll(".carrito-numero")) {
            numero.textContent = unidades;
            numero.classList.toggle("vacio", unidades === 0);
        }
    }

    // ---------- Formatos ----------

    // 20000 -> "$ 20.000"
    function pesos(valor) {
        return "$ " + Math.round(valor).toLocaleString("es-CO");
    }

    // "2026-12-15T14:05:30" -> partes, sin cambiar de zona horaria.
    function partesFecha(texto) {
        const m = /^(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}):(\d{2}))?/.exec(texto || "");
        if (!m) return null;
        return { anio: m[1], mes: m[2], dia: m[3], hora: Number(m[4] || 0), minuto: m[5] || "00" };
    }

    // "dd/MM/yyyy", y con hora: "dd/MM/yyyy h:mm p.m." o "dd/MM/yyyy HH:mm" (24 horas).
    function fecha(texto, conHora) {
        const p = partesFecha(texto);
        if (!p) return "";
        const dia = `${p.dia}/${p.mes}/${p.anio}`;
        if (conHora === "24") {
            return `${dia} ${String(p.hora).padStart(2, "0")}:${p.minuto}`;
        }
        if (conHora) {
            const h12 = p.hora % 12 === 0 ? 12 : p.hora % 12;
            return `${dia} ${h12}:${p.minuto} ${p.hora < 12 ? "a.m." : "p.m."}`;
        }
        return dia;
    }

    // Crea un elemento: el("span", "precio", "$ 20.000")
    function el(etiqueta, clase, texto) {
        const nodo = document.createElement(etiqueta);
        if (clase) nodo.className = clase;
        if (texto !== undefined && texto !== null) nodo.textContent = texto;
        return nodo;
    }

    // ---------- Tarjeta de producto (catálogo, inicio y "También te puede interesar") ----------

    function puedeComprar() {
        return !usuario || !usuario.admin;
    }

    function tarjetaProducto(producto) {
        const articulo = el("article", "producto");

        const enlace = el("a", "producto-enlace");
        enlace.href = "producto.html?id=" + producto.id;
        const imagen = el("img");
        imagen.src = "img/productos/" + encodeURIComponent(producto.imagen);
        imagen.alt = producto.nombre;
        imagen.loading = "lazy";
        enlace.append(imagen, el("h3", null, producto.nombre));

        const zona = el("div", "producto-compra");
        zona.append(el("span", "precio", pesos(producto.precio)));
        if (producto.existencias > 0 && producto.existencias <= 5) {
            zona.append(el("span", "quedan", "Quedan " + producto.existencias));
        }
        if (producto.existencias <= 0) {
            zona.append(el("span", "agotado", "Agotado"));
        }

        articulo.append(enlace, el("p", null, producto.descripcion), zona);

        if (producto.existencias > 0 && puedeComprar()) {
            const form = el("form", "form-agregar");
            form.method = "post";
            form.action = "/carrito/agregar";
            const oculto = el("input");
            oculto.type = "hidden";
            oculto.name = "productoId";
            oculto.value = producto.id;
            const boton = el("button", "boton boton-agregar", "Agregar al carrito");
            boton.type = "submit";
            form.append(oculto, boton);
            articulo.append(form);
        } else {
            const detalle = el("a", "boton boton-secundario boton-agregar ver-detalle", "Ver detalle");
            detalle.href = "producto.html?id=" + producto.id;
            articulo.append(detalle);
        }
        return articulo;
    }

    // ---------- Quién puede ver cada página ----------
    // <body data-acceso="...">:
    //   entrada  Entrar y Crear cuenta (si ya hay sesión, se sigue de largo)
    //   tienda   con cuenta o como invitado (si no eligió, va a Entrar)
    //   cuenta   hace falta una cuenta (Tu perfil, Ajustes)
    //   cliente  hace falta una cuenta de cliente (pagar, Mis compras)
    //   admin    solo el personal
    //   libre    cualquiera

    function ir(ruta) {
        document.documentElement.style.visibility = "hidden";
        location.replace(ruta);
    }

    function pedirCuenta() {
        sessionStorage.setItem(SIGUIENTE_KEY, location.pathname + location.search);
        ir("login.html");
    }

    // Devuelve false si la página manda a otra.
    function revisarAcceso() {
        const acceso = document.body.dataset.acceso || "libre";
        const pagina = document.body.dataset.pagina || "";

        if (new URLSearchParams(location.search).has("invitado")) {
            // "Entrar como invitado": ver la tienda sin cuenta.
            localStorage.setItem(INVITADO_KEY, "si");
            ir("index.html");
            return false;
        }
        if (acceso === "entrada" && usuario) {
            ir(pagina === "registro" ? "ajustes.html" : usuario.admin ? "admin.html" : "index.html");
            return false;
        }
        if (acceso === "tienda" && !usuario && !invitado) {
            ir("login.html");
            return false;
        }
        if ((acceso === "cuenta" || acceso === "cliente" || acceso === "admin") && !usuario) {
            pedirCuenta();
            return false;
        }
        if (acceso === "cliente" && usuario.admin) {
            if (pagina === "compras") {
                ir("admin-ventas.html");
            } else {
                avisar("error", "Las compras se hacen con una cuenta de cliente: el personal no compra.");
                ir("carrito.html");
            }
            return false;
        }
        if (acceso === "admin" && !usuario.admin) {
            ir("sin-permiso.html");
            return false;
        }
        return true;
    }

    // Enlaces del menú según la cuenta: data-ver="sin-cuenta | con-cuenta | cliente | admin | no-admin".
    function pintarMenu() {
        const ver = {
            "sin-cuenta": !usuario,
            "con-cuenta": Boolean(usuario),
            "cliente": Boolean(usuario) && !usuario.admin,
            "admin": Boolean(usuario) && usuario.admin,
            "no-admin": !usuario || !usuario.admin
        };
        for (const elemento of document.querySelectorAll("[data-ver]")) {
            elemento.hidden = !ver[elemento.dataset.ver];
        }
        pintarNumeroCarrito();
    }

    const puedeVer = revisarAcceso();

    // Lo que usan los demás archivos .js
    window.naturalnet = {
        usuario,
        invitado,
        puedeVer,
        api,
        ErrorApi,
        guardarToken,
        salir,
        avisar,
        mostrarAviso,
        mostrarErrores,
        limpiarErrores,
        carrito,
        pintarNumeroCarrito,
        pesos,
        fecha,
        el,
        tarjetaProducto,
        puedeComprar,
        pedirCuenta,
        SIGUIENTE_KEY,
        INVITADO_KEY
    };

    if (!puedeVer) return;

    pintarMenu();
    avisoPendiente();

    if (usuario) {
        // Como el curso: no se confía solo en leer el token; se le pregunta al servidor quién es.
        // Si responde 401, api() borra el token y manda a Entrar.
        api("/api/auth/me").catch(() => {});
        // Cuando venza el token, se pide entrar otra vez.
        const falta = usuario.vence - Date.now();
        if (falta < 2147483647) {
            setTimeout(() => salir("error", SESION_VENCIDA, true), Math.max(0, falta));
        }
    }

    // Si se entra o se sale en otra pestaña, esta se actualiza.
    window.addEventListener("storage", evento => {
        if (evento.key === TOKEN_KEY) location.reload();
        if (evento.key === CARRITO_KEY) pintarNumeroCarrito();
    });
})();
