(() => {
    "use strict";

    const STORAGE_KEY_TEMA = "naturalnet_modo_oscuro";
    const SCROLL_THRESHOLD = 300;

    function aplicarModoOscuro(activo) {
        document.body.classList.toggle("oscuro", activo);
        try {
            localStorage.setItem(STORAGE_KEY_TEMA, activo ? "1" : "0");
        } catch (_) {
            // Ignorar si el almacenamiento está bloqueado
        }
    }

    function obtenerModoOscuroGuardado() {
        try {
            return localStorage.getItem(STORAGE_KEY_TEMA) === "1";
        } catch (_) {
            return false;
        }
    }

    function inicializarModoOscuro() {
        const estadoInicial = obtenerModoOscuroGuardado();
        aplicarModoOscuro(estadoInicial);

        let boton =
            document.querySelector("[data-toggle-oscuro], #btn-modo-oscuro, .btn-modo-oscuro");

        if (!boton) {
            boton = document.createElement("button");
            boton.type = "button";
            boton.id = "btn-modo-oscuro";
            boton.className = "btn-modo-oscuro";

            const nav = document.querySelector("header .navbar, nav.navbar, header nav, header");
            if (nav) {
                nav.appendChild(boton);
            } else {
                document.body.prepend(boton);
            }
        }

        function sincronizarBoton() {
            const esOscuro = document.body.classList.contains("oscuro");
            boton.setAttribute("aria-pressed", String(esOscuro));
            boton.setAttribute(
                "aria-label",
                esOscuro ? "Desactivar modo oscuro" : "Activar modo oscuro"
            );
            if (!boton.dataset.customLabel) {
                boton.textContent = esOscuro ? "☀️ Modo claro" : "🌙 Modo oscuro";
            }
        }

        sincronizarBoton();

        boton.addEventListener("click", () => {
            const nuevoEstado = !document.body.classList.contains("oscuro");
            aplicarModoOscuro(nuevoEstado);
            sincronizarBoton();
        });
    }

    function inicializarVolverArriba() {
        let botonSubir =
            document.querySelector("[data-volver-arriba], #btn-volver-arriba, .btn-volver-arriba");

        if (!botonSubir) {
            botonSubir = document.createElement("button");
            botonSubir.type = "button";
            botonSubir.id = "btn-volver-arriba";
            botonSubir.className = "btn-volver-arriba";
            botonSubir.textContent = "↑ Volver arriba";
            botonSubir.setAttribute("aria-label", "Volver arriba");
            document.body.appendChild(botonSubir);
        }

        botonSubir.style.display = "none";

        function actualizarVisibilidad() {
            const superoUmbral = window.scrollY > SCROLL_THRESHOLD || document.documentElement.scrollTop > SCROLL_THRESHOLD;
            botonSubir.classList.toggle("visible", superoUmbral);
            botonSubir.style.display = superoUmbral ? "" : "none";
        }

        botonSubir.addEventListener("click", () => {
            window.scrollTo({
                top: 0,
                behavior: "smooth"
            });
        });

        window.addEventListener("scroll", actualizarVisibilidad, { passive: true });
        actualizarVisibilidad();
    }

    function normalizarRuta(ruta) {
        if (!ruta) return "/";
        let limpia = ruta.split("?")[0].split("#")[0];
        if (!limpia.startsWith("/")) {
            limpia = "/" + limpia;
        }
        if (limpia === "/index.html") {
            return "/";
        }
        return limpia.replace(/\/+$/, "") || "/";
    }

    function inicializarEnlaceActivo() {
        const enlaces = Array.from(
            document.querySelectorAll("header nav a[href], .navbar a[href], nav a[href]")
        );
        if (enlaces.length === 0) return;

        const rutaActual = normalizarRuta(window.location.pathname);

        enlaces.forEach((enlace) => {
            enlace.classList.remove("activo");
        });

        let coincidenciaExacta = null;

        for (const enlace of enlaces) {
            const href = enlace.getAttribute("href");
            if (!href || href.startsWith("#") || href.startsWith("mailto:") || href.startsWith("tel:")) {
                continue;
            }

            let rutaEnlace;
            try {
                const urlResuelta = new URL(href, window.location.origin);
                if (urlResuelta.origin !== window.location.origin) continue;
                rutaEnlace = normalizarRuta(urlResuelta.pathname);
            } catch (_) {
                rutaEnlace = normalizarRuta(href);
            }

            if (rutaEnlace === rutaActual) {
                coincidenciaExacta = enlace;
                break;
            }
        }

        if (coincidenciaExacta) {
            coincidenciaExacta.classList.add("activo");
        }
    }

    function inicializarComun() {
        inicializarModoOscuro();
        inicializarVolverArriba();
        inicializarEnlaceActivo();
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", inicializarComun);
    } else {
        inicializarComun();
    }
})();