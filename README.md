# Naturalnet 🌿

Página web de una tienda naturista: vitaminas, tés naturales, mieles y endulzantes.

- **HTML y CSS** para lo visual (carpeta `frontend/`).
- **Java con Spring Boot** para la API REST, con inicio de sesión por **JWT** (sesiones 08 y 09 del curso).
- **MySQL** como base de datos.
- **JavaScript** en cada página: pide los datos a la API con el token y los muestra.

## Requisitos

- JDK 21 o más nuevo.
- MySQL Server 8 (y MySQL Workbench para ver las tablas).
- IntelliJ IDEA (o Maven 3.9+ si se ejecuta por consola) para el **backend**.
- VS Code con la extensión **Live Server** para el **frontend**.

## Cómo ejecutarlo

Son dos aplicaciones, como en la sesión 09 del curso: el **backend** (API Spring Boot en
`localhost:8081`) y el **frontend** (HTML, CSS y JS con Live Server en `127.0.0.1:5500`).

### 1. Backend (carpeta `backend/`)

1. Inicia MySQL. No hace falta crear la base: `naturalnet` se crea sola la primera vez.
2. Dentro de `backend/` crea el archivo `local.properties` con tu contraseña de root:

   ```properties
   spring.datasource.password=TU_CLAVE
   ```

   Git ignora ese archivo, así que cada uno pone la suya y nunca se sube.
3. En IntelliJ abre la carpeta `backend` (si pregunta, elige **Load Maven project**) y ejecuta
   `com.naturalnet.NaturalnetApplication`. Por consola, dentro de `backend/`: `mvn spring-boot:run`.
4. Espera a que la consola diga `Started NaturalnetApplication`. La API queda en <http://localhost:8081>
   (Swagger en <http://localhost:8081/swagger-ui.html>).

La primera vez, la carga inicial crea las 3 categorías y los 60 productos de
`backend/src/main/resources/datos/productos.txt`. Si ya hay productos, no vuelve a cargarlos.

### 2. Frontend (carpeta `frontend/`)

1. En VS Code abre **la carpeta `frontend`** (no la raíz del proyecto).
2. Clic derecho en `index.html` → **Open with Live Server**. Se abre <http://127.0.0.1:5500>.

El frontend llama a la API en `API_BASE_URL` (`frontend/js/comun.js`). El backend solo acepta
llamadas desde `http://127.0.0.1:5500` (CORS, `naturalnet.cors.origin`): ábrelo con `127.0.0.1`,
no con `localhost`.

## Páginas (frontend)

| Ruta | Qué hace |
|---|---|
| `index.html` | Inicio, con productos destacados de cada categoría |
| `productos.html?buscar=&categoria=` | Catálogo con buscador y filtro por categoría |
| `producto.html?id=21` | Página de un producto: precio, existencias, cantidad, «Agregar al carrito» y «Comprar ahora» |
| `sobre-nosotros.html` | Página del autor |
| `contacto.html` | Formulario de soporte |
| `da-tu-opinion.html` | Tu perfil: opiniones con estrellas y promedio |
| `login.html`, `registro.html`, `login.html?invitado` | Entrar, crear cuenta de cliente o entrar como invitado |
| `ajustes.html` | Cambiar la clave y cerrar sesión |
| `carrito.html` | Carrito de compras (clientes e invitados) |
| `compra.html` | Finalizar compra: dirección, teléfono y forma de pago (hace falta cuenta de cliente) |
| `compras.html` | Mis compras: pedidos del cliente y su estado; cancelar si sigue pendiente |
| `admin.html` | Panel del personal (solo administradores) |
| `admin-productos.html`, `admin-producto-form.html?id=` | Crear, editar y borrar productos (con precio y existencias) |
| `admin-ventas.html` | Ver todos los pedidos y cambiar su estado |
| `admin-mensajes.html` | Ver, marcar como leídos y borrar los mensajes de soporte |
| `admin-opiniones.html` | Borrar opiniones |
| `admin-personal.html` | Ver el personal (se agrega solo desde MySQL) |

Cada página es HTML estático que pide sus datos a la API con JavaScript, como el frontend de la
sesión 09. Quién puede ver cada página lo decide `comun.js` (`<body data-acceso="...">`); lo privado
lo protege la API con el token.

## Inicio de sesión con JWT

Igual que en las sesiones 08 y 09 del curso (`SecurityConfig`, `JwtService`, `AuthService`,
`AuthController` y `SecurityProblemHandlers`):

1. **Entrar** manda el correo y la clave a `POST /api/auth/login`. Spring Security los revisa contra
   las tablas `personal` y `cliente` (claves con BCrypt) y devuelve un **JWT** firmado con HS256:
   `{ "accessToken": "...", "tokenType": "Bearer", "expiresIn": 900 }`.
2. La página guarda el token en `localStorage` y lo manda en cada petición protegida:
   `Authorization: Bearer <token>`. El servidor no guarda sesiones (`STATELESS`, sin cookies ni CSRF).
3. El token lleva el correo (`sub`) y el rol (`roles`: `ADMIN` o `CLIENTE`) y **dura 15 minutos**.
   Si vence o es falso, la API responde `401` y la página pide entrar otra vez.
4. **Cerrar sesión** (en Ajustes) borra el token del navegador.

Los roles: **ADMIN** (tabla `personal`) administra; **CLIENTE** compra. Lo público (catálogo, opiniones,
soporte, crear cuenta) no pide token. `GET /api/auth/me` dice quién es el dueño del token.

La clave del token y su duración están en `application.properties` (`naturalnet.jwt.*`).
CORS deja usar la API desde `http://127.0.0.1:5500` (Live Server), como en la sesión 09.

## API REST y Swagger

Responde JSON con DTO (nunca las entidades) y, si algo falla, un **ProblemDetail**
(`application/problem+json`) sin detalles internos: `400` con `errors` por campo, `401` sin token
válido, `403` sin el rol, `404` si no existe y `409` si choca con los datos (por ejemplo, un agotado).

| Método y ruta | Quién | Qué hace |
|---|---|---|
| `POST /api/auth/login` | Todos | Devuelve el JWT |
| `POST /api/auth/registro` | Todos | Crea una cuenta de cliente (`201`) |
| `GET /api/auth/me` | Con token | Correo y roles del token |
| `GET /api/cuenta`, `PUT /api/cuenta/clave` | Con token | Mis datos; cambiar la clave |
| `GET /api/productos?buscar=&categoria=` | Todos | Lista de productos (la usa la búsqueda en vivo) |
| `GET /api/productos/{id}`, `/{id}/relacionados` | Todos | Un producto; otros de su categoría |
| `POST /api/productos`, `PUT` y `DELETE /api/productos/{id}` | ADMIN | Crear (`201`), editar y borrar (`204`) |
| `GET /api/categorias` | Todos | Las categorías y sus claves |
| `GET /api/opiniones`, `/api/opiniones/resumen` | Todos | Opiniones; promedio y cantidad |
| `POST /api/opiniones` | Con token | Publicar una opinión |
| `DELETE /api/opiniones/{id}` | ADMIN | Borrar una opinión |
| `POST /api/contacto` | Todos | Mensaje de soporte |
| `POST /api/ventas` | CLIENTE | Comprar los productos del carrito (`201`) |
| `GET /api/ventas/mias`, `PUT /api/ventas/{id}/cancelar` | CLIENTE | Mis compras; cancelar si está pendiente |
| `GET /api/admin/resumen`, `/mensajes`, `/personal`, `/ventas` | ADMIN | Panel y listas |
| `PUT /api/admin/mensajes/{id}/leido`, `DELETE /api/admin/mensajes/{id}` | ADMIN | Mensajes de soporte |
| `PUT /api/admin/ventas/{id}/estado` | ADMIN | Cambiar el estado de un pedido |

La documentación OpenAPI se ve en <http://localhost:8081/swagger-ui.html> (el JSON en `/v3/api-docs`).
Para probar lo protegido: haz login, copia el `accessToken` y pégalo en **Authorize**.

## Ventas

1. Al presionar la imagen o el nombre de un producto se abre su página (`producto.html?id=21`), donde se
   elige la cantidad y se puede **Agregar al carrito** o **Comprar ahora** (agrega y va directo a pagar).
   En **Productos** (o en los destacados del inicio) cada producto muestra también su precio y el botón
   **Agregar al carrito**. Se agrega sin salir de la página y sube el número del carrito en el menú. Si quedan 5 o menos sale «Quedan N»; con 0, «Agotado» y sin botón.
2. En el **carrito** se cambian cantidades o se quitan productos. El carrito vive en el navegador
   (`localStorage`, no en MySQL), así que el invitado también puede llenarlo y se conserva al
   iniciar sesión. Al pagar se mandan sus productos a `POST /api/ventas`; los precios los pone el servidor.
3. **Finalizar compra** pide iniciar sesión como cliente, la dirección, el teléfono y cómo va a
   pagar (efectivo contra entrega o transferencia). La página no cobra ni pide datos de tarjetas.
4. Al confirmar se guarda la venta y se descuentan las existencias en una sola transacción: si un
   producto ya no alcanza, no se guarda nada y se avisa en el carrito. Los productos se bloquean
   mientras se compra (`SELECT ... FOR UPDATE`) para no vender dos veces la última unidad.
5. El pedido empieza **Pendiente**. El personal lo pasa a **Enviada** o **Entregada** en
   `admin-ventas.html`. Si se **cancela** (el cliente solo puede mientras está pendiente), las unidades
   vuelven a las existencias y ya no se puede reabrir.

El personal no compra: para ellos no aparece el carrito.

## Buscador

Busca sin importar tildes ni mayúsculas: "te" encuentra "Té Verde". Cada palabra
buscada debe ser el comienzo de una palabra del producto. Primero busca en los
nombres; si ninguno coincide, busca también en las descripciones ("energia", "huesos").
Los resultados cambian mientras escribes.

## Pruebas en Postman

> La colección es de antes del JWT: las peticiones a páginas y de administración ya no sirven así
> (ahora la administración es `POST/PUT/DELETE /api/productos` con `Authorization: Bearer <token>`
> y las páginas están en el frontend, no en el backend).

La colección `postman/Naturalnet-Productos.postman_collection.json` prueba la parte de
productos con 34 peticiones y 120 comprobaciones:

1. **API de productos:** `/api/productos` con buscador sin tildes, filtro por categoría,
   búsqueda en la descripción y búsquedas sin resultados.
2. **Páginas:** inicio, catálogo y administración.
3. **Administración:** errores de validación, crear, editar y borrar un producto de prueba.
   Al terminar lo borra, así la base queda igual que antes.

Para usarla: arranca el proyecto, en Postman elige **Import** y abre el archivo, y luego
**Run collection** con todas las peticiones en orden. La variable `baseUrl` de la colección
apunta a `http://localhost:8080`.

## Base de datos

Spring crea y actualiza las tablas solo a partir de cada entidad (`ddl-auto=update`).
También se pueden crear a mano con los scripts de `database/`: primero `schema.sql`
(base y tablas) y después `data.sql` (3 categorías y 60 productos con precio y 25 unidades).

Si tu base es de antes de las ventas, no hay que borrarla: al arrancar, Spring agrega las
columnas `precio` y `existencias` y las tablas nuevas, y a cada producto con precio 0 le pone
el precio de `datos/productos.txt` y 25 unidades.

| Tabla | Para qué |
|---|---|
| `categoria` | Vitaminas, Tés y Mieles |
| `producto` | Los productos, con su categoría (`categoria_id`), precio y existencias |
| `mensaje_contacto` | Mensajes del formulario de soporte |
| `opinion` | Opiniones con 1 a 5 estrellas |
| `personal` | Administradores (se insertan desde MySQL; la clave se cifra al arrancar) |
| `cliente` | Clientes que crearon su cuenta |
| `venta` | Un pedido: cliente, fecha, estado, forma de pago, dirección, teléfono y total |
| `detalle_venta` | Los productos de cada pedido, con el nombre y el precio que tenían al comprar |

El diagrama está en `database/diagrama.png` (todavía sin `venta` ni `detalle_venta`).
Si tu base tiene la tabla `persistent_logins` (de cuando la sesión duraba un año), ya no se usa
y se puede borrar.

## Estructura

Separado en backend y frontend, como la sesión 09 del curso (`demo/` y `frontend/`).
El backend va por capas: HTTP → `controller` → `service` → `repository` → MySQL.

```
backend/                         API REST con Spring Boot (se abre en IntelliJ)
    pom.xml
    local.properties             Tu contraseña de MySQL (no se sube)
    src/main/java/com/naturalnet/
        NaturalnetApplication.java   Arranca el proyecto
        controller/                  API REST (@RestController): login, cuenta, catálogo, compras y administración
        service/                     Reglas y transacciones (buscador, CRUD, cuentas, JWT y ventas)
        repository/                  Acceso a datos con Spring Data JPA
        entity/                      Entidades JPA (una por tabla)
        dto/                         Datos de entrada (...Request) y de salida (...Response)
        exception/                   Excepciones y manejador global (ProblemDetail)
        security/                    Cuenta (correo, clave y rol), errores 401/403 y cifrado de claves del personal
        config/                      Seguridad con JWT y CORS, OpenAPI y carga inicial
    src/main/resources/
        application.properties       Configuración (MySQL, JWT, CORS, springdoc)
        datos/productos.txt          Productos de la carga inicial (con su precio)
    src/test/java/                   Pruebas automáticas (JUnit, Mockito y MockMvc)
frontend/                        Páginas (se abre con Live Server en VS Code)
    *.html                       Una página por archivo
    css/                         Estilos
    js/comun.js                  API_BASE_URL, token en localStorage, api() con Bearer, menú y carrito
    js/                          El JavaScript de cada página
    img/                         Imágenes (productos, íconos, autor)
database/                        schema.sql, data.sql y diagrama de la base de datos
postman/                         Colección de pruebas para Postman
```

Las pruebas se corren con `mvn test` dentro de `backend/` (no necesitan MySQL). `SecurityFlowTest`
prueba el login, el token (vencido, alterado o de otro emisor), los `401`/`403` por rol y CORS, como en el curso.


## diagramas 

<img width="942" height="556" alt="image" src="https://github.com/user-attachments/assets/937caf05-41c4-428f-9eb6-0ae1f2ede2bd" />
<img width="1065" height="725" alt="image" src="https://github.com/user-attachments/assets/b71f20d7-c3fd-42a5-b11f-caea7d3d3180" />



## Equipo

| Persona | Parte |
|---|---|
| Keiler | Base Spring Boot, Inicio, Productos y administración de productos |
| Andrés | Soporte (contacto), Sobre nosotros y administración de mensajes |
| Hamilton | Opiniones, estilos comunes y base de datos |
