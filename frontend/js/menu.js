// Menú de tres líneas (☰): al presionarlo se muestran Inicio, Productos, Autor, etc.
// Se cierra al volver a presionarlo, al elegir una opción, al hacer clic afuera o con la tecla Esc.
(() => {
    "use strict";

    const navbar = document.querySelector(".navbar");
    const boton = navbar && navbar.querySelector(".menu-boton");
    const menu = navbar && navbar.querySelector(".menu-links");
    if (!boton || !menu) return;

    function abrir(abierto) {
        navbar.classList.toggle("menu-abierto", abierto);
        boton.setAttribute("aria-expanded", String(abierto));
        boton.setAttribute("aria-label", abierto ? "Cerrar el menú" : "Abrir el menú");
    }

    // Marca en verde la página en la que estás (si la plantilla no la marcó ya).
    if (!menu.querySelector("a.activo")) {
        // Se compara solo el nombre del archivo, así funciona en Live Server y en IntelliJ.
        // La página de un producto marca "Productos".
        const archivo = (ruta) => ruta.split("/").pop() || "index.html";
        const actual = { "producto.html": "productos.html" }[archivo(location.pathname)] || archivo(location.pathname);
        for (const enlace of menu.querySelectorAll("a")) {
            if (archivo(new URL(enlace.href).pathname) === actual) {
                enlace.classList.add("activo");
                break;
            }
        }
    }

    const estaAbierto = () => navbar.classList.contains("menu-abierto");

    boton.addEventListener("click", () => abrir(!estaAbierto()));

    menu.addEventListener("click", (evento) => {
        if (evento.target.closest("a")) abrir(false);
    });

    document.addEventListener("click", (evento) => {
        if (estaAbierto() && !navbar.contains(evento.target)) abrir(false);
    });

    document.addEventListener("keydown", (evento) => {
        if (evento.key === "Escape" && estaAbierto()) {
            abrir(false);
            boton.focus();
        }
    });
})();
