# Naturalnet 🌿

Página web de una tienda naturista: vitaminas, tés naturales, mieles y endulzantes.

- **HTML y CSS** para lo visual (plantillas Thymeleaf).
- **Java con Spring Boot** para las funciones.
- **MySQL** como base de datos.
- **JavaScript** en cada parte (búsqueda en vivo, validaciones, modo oscuro).

## Requisitos

- JDK 21 o más nuevo.
- MySQL Server 8 (y MySQL Workbench para ver las tablas).
- IntelliJ IDEA (o Maven 3.9+ si se ejecuta por consola).

## Cómo ejecutarlo

1. Inicia MySQL. No hace falta crear la base: `naturalnet` se crea sola la primera vez.
2. En la raíz del proyecto crea el archivo `local.properties` con tu contraseña de root:

   ```properties
   spring.datasource.password=TU_CLAVE
   ```

   Git ignora ese archivo, así que cada uno pone la suya y nunca se sube.
3. Abre la carpeta en IntelliJ (si pregunta, elige **Load Maven project**) y ejecuta
   `com.naturalnet.NaturalnetApplication`.
   Por consola: `mvn spring-boot:run`.
4. Cuando la consola diga `Started NaturalnetApplication`, entra a <http://localhost:8081>.

La primera vez, la carga inicial crea las 3 categorías y los 60 productos de
`src/main/resources/datos/productos.txt`. Si ya hay productos, no vuelve a cargarlos.

## Páginas

| Ruta | Qué hace |
|---|---|
| `/` | Inicio, con productos destacados de cada categoría |
| `/productos?buscar=&categoria=` | Catálogo con buscador y filtro por categoría |
| `/sobre-nosotros` | Página del autor |
| `/contacto` | Formulario de soporte |
| `/opiniones` | Opiniones con estrellas y promedio |
| `/login`, `/registro`, `/invitado` | Entrar, crear cuenta de cliente o entrar como invitado |
| `/ajustes` | Cambiar la clave y cerrar sesión |
| `/admin` | Panel del personal (solo administradores) |
| `/admin/productos` | Crear, editar y borrar productos |
| `/admin/mensajes` | Ver, marcar como leídos y borrar los mensajes de soporte |
| `/admin/opiniones` | Borrar opiniones |
| `/admin/personal` | Ver el personal (se agrega solo desde MySQL) |

## API REST y Swagger

La API es de solo lectura y no pide sesión. Responde JSON con DTO (nunca las entidades) y,
si algo falla, un **ProblemDetail** (`application/problem+json`) sin detalles internos.

| Método y ruta | Respuesta |
|---|---|
| `GET /api/productos?buscar=&categoria=` | Lista de productos (la usa la búsqueda en vivo) |
| `GET /api/productos/{id}` | Un producto; `404` si no existe, `400` si el id no es un número |
| `GET /api/categorias` | Las categorías y sus claves |
| `GET /api/opiniones/resumen` | Promedio y cantidad de opiniones |

La documentación OpenAPI se ve en <http://localhost:8081/swagger-ui.html>
(el JSON en `/v3/api-docs`).

## Buscador

Busca sin importar tildes ni mayúsculas: "te" encuentra "Té Verde". Cada palabra
buscada debe ser el comienzo de una palabra del producto. Primero busca en los
nombres; si ninguno coincide, busca también en las descripciones ("energia", "huesos").
Con JavaScript los resultados cambian mientras escribes; sin JavaScript el formulario
funciona igual al presionar **Buscar**.

## Pruebas en Postman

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
(base y tablas) y después `data.sql` (3 categorías y 60 productos).

| Tabla | Para qué |
|---|---|
| `categoria` | Vitaminas, Tés y Mieles |
| `producto` | Los productos, con su categoría (`categoria_id`) |
| `mensaje_contacto` | Mensajes del formulario de soporte |
| `opinion` | Opiniones con 1 a 5 estrellas |
| `personal` | Administradores (se insertan desde MySQL; la clave se cifra al arrancar) |
| `cliente` | Clientes que crearon su cuenta |
| `persistent_logins` | Sesiones abiertas ("seguir conectado") |

El diagrama está en `database/diagrama.png`.

## Estructura

Ordenada por capas, como en el curso de Spring Boot:
HTTP → `controller` → `service` → `repository` → MySQL.

```
src/main/java/com/naturalnet/
    NaturalnetApplication.java   Arranca el proyecto
    controller/                  Páginas (Thymeleaf) y API REST (@RestController)
    service/                     Reglas y transacciones (buscador, CRUD, cuentas)
    repository/                  Acceso a datos con Spring Data JPA
    entity/                      Entidades JPA (una por tabla)
    dto/                         Datos de entrada (...Request) y de salida (...Response)
    exception/                   Excepciones y manejador global (ProblemDetail)
    security/                    Cuenta que inició sesión y cifrado de claves del personal
    config/                      Seguridad, modo invitado, OpenAPI y carga inicial
src/main/resources/
    application.properties       Configuración (MySQL, Thymeleaf, springdoc)
    templates/                   Páginas HTML (Thymeleaf)
    static/css, static/js, static/img
    datos/productos.txt          Productos de la carga inicial
src/test/java/                   Pruebas automáticas (JUnit, Mockito y MockMvc)
database/                        schema.sql, data.sql y diagrama de la base de datos
postman/                         Colección de pruebas para Postman
```

Las pruebas se corren con `mvn test` (no necesitan MySQL).

## Equipo

| Persona | Parte |
|---|---|
| Keiler | Base Spring Boot, Inicio, Productos y administración de productos |
| Andrés | Soporte (contacto), Sobre nosotros y administración de mensajes |
| Hamilton | Opiniones, estilos comunes y base de datos |
