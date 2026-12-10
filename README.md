# Naturalnet 🌿

Página web de una tienda naturista: vitaminas, tés naturales, mieles y endulzantes.
El diseño está hecho con **HTML y CSS**. Las funciones las da un **servidor en Java**
que usa solo la librería estándar (`com.sun.net.httpserver`), sin instalar nada más.

## Cómo ejecutarlo

Se necesita Java 17 o superior (sirve el JDK que trae IntelliJ).

**Opción 1 – doble clic:** abre `iniciar.bat`. Compila, arranca el servidor y abre
el navegador en <http://localhost:8080>.

**Opción 2 – IntelliJ:** abre la carpeta del proyecto, marca `src` como *Sources Root*
(clic derecho → *Mark Directory as* → *Sources Root*) y ejecuta `naturalnet.Main`.
La carpeta de trabajo debe ser la raíz del proyecto (donde está `index.html`).

**Opción 3 – consola:**

```bash
javac -encoding UTF-8 -d out src/naturalnet/*.java
java -cp out naturalnet.Main
```

> **Importante:** los productos, el formulario de soporte y las opiniones los pone Java.
> Si abres los `.html` con doble clic, con Live Server de VS Code o con la vista previa de
> IntelliJ, no pasan por Java y verás un aviso rojo en lugar de los productos.
> Siempre entra por `http://localhost:8080`.

## Funciones en Java

| Función | Página | Clases |
|---|---|---|
| Buscador de productos (ignora tildes y mayúsculas) y filtro por categoría | Productos e Inicio | `Catalogo`, `Producto`, `Categoria`, `ProductosHandler` |
| Formulario de soporte que valida los datos y guarda el mensaje | Soporte | `MensajeContacto`, `ContactoHandler` |
| Opiniones con calificación de 1 a 5 estrellas, lista y promedio | Tu perfil | `Opinion`, `OpinionesHandler` |
| Entrega de páginas, CSS e imágenes, con bloqueo de rutas privadas | Todas | `ArchivosHandler` |
| Ayudas: leer formularios, plantillas, escapar HTML | — | `Web`, `ArchivoDatos` |

- Los productos se leen de `data/productos.txt` (una línea por producto:
  `categoria|nombre|imagen|descripcion`). Para agregar un producto basta con agregar una línea.
- Los mensajes se guardan en `data/mensajes.txt` y las opiniones en `data/opiniones.txt`.
- Todo lo que escribe el usuario se escapa antes de mostrarlo, así nadie puede meter
  código HTML en la página.
- Después de enviar un formulario el servidor redirige, así al recargar la página no se
  envía dos veces.

## Estructura

```
index.html            Inicio
views/                Productos, Autor, Soporte y Perfil/Opiniones
css/                  Un archivo por página + main.css (menú, formularios) y layout.css
img/                  Imágenes del sitio y de los productos
src/naturalnet/       Servidor en Java
data/                 Productos y datos guardados
iniciar.bat           Compila y arranca en Windows
```
