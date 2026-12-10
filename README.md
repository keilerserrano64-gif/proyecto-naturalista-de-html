# Naturalnet 🌿

Página web de una tienda naturista: vitaminas, tés naturales, mieles y endulzantes.
El diseño está hecho con **HTML y CSS**. Las funciones las da un **servidor en Java**
con `com.sun.net.httpserver`, H2 para el catálogo y las reseñas, y MySQL para Soporte.

## Cómo ejecutarlo

Se necesita Java 17 o superior y Maven. Maven descarga H2 al compilar por primera vez.

**Opción 1 – doble clic:** abre `iniciar.bat`. Compila, arranca el servidor y abre
el navegador en <http://localhost:8081>.

**Opción 2 – IntelliJ:** abre `pom.xml` como proyecto Maven y ejecuta
`naturalnet.Main` con la raíz del proyecto como carpeta de trabajo.

**Opción 3 – consola:** ejecuta estos comandos desde la raíz del proyecto.

```bash
mvn package
java -jar target/naturalnet.jar
```

> **Importante:** los productos, el formulario de soporte y las opiniones los pone Java.
> Si abres los `.html` con doble clic, con Live Server de VS Code o con la vista previa de
> IntelliJ, no pasan por Java y verás un aviso rojo en lugar de los productos.
> Siempre entra por `http://localhost:8081`.

## Funciones en Java

| Función | Página | Clases |
|---|---|---|
| Buscador de productos (ignora tildes y mayúsculas) y filtro por categoría | Productos e Inicio | `Catalogo`, `Producto`, `Categoria`, `ProductosHandler` |
| Formulario de soporte que valida los datos y guarda el mensaje | Soporte | `MensajeContacto`, `ContactoHandler` |
| Opiniones con calificación de 1 a 5 estrellas, lista y promedio | Tu perfil | `Opinion`, `OpinionesHandler` |
| Entrega de páginas, CSS e imágenes, con bloqueo de rutas privadas | Todas | `ArchivosHandler` |
| Ayudas: leer formularios, plantillas, escapar HTML | — | `Web`, `ArchivoDatos` |

- Todo lo que escribe el usuario se escapa antes de mostrarlo, así nadie puede meter
  código HTML en la página.
- Después de enviar un formulario el servidor redirige, así al recargar la página no se
  envía dos veces.

## Base de datos

H2 crea `data/naturalnet.mv.db` al iniciar. Las tablas `productos`, `mensajes`
y `opiniones` contienen el catálogo, el historial de soporte anterior y las reseñas.

El primer arranque importa `data/productos.txt` y, si existen, `data/mensajes.txt`
y `data/opiniones.txt`. Los archivos originales se conservan y la importación
se registra para evitar duplicados. Después de la importación, edita la tabla
`productos` con un cliente H2 y reinicia el servidor para recargar el catálogo.

Para abrir la base con un cliente, detén primero el servidor y usa la URL
`jdbc:h2:file:/ruta/absoluta/al/proyecto/data/naturalnet`. El usuario local
es `sa` y la contraseña está vacía.

### Soporte en MySQL

1. Inicia MySQL 8 y ejecuta `sql/naturalnet.sql` en MySQL Workbench.
2. Crea `local.properties` en la raíz del proyecto con tus datos de conexión.
   Git ignora ese archivo.

   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/naturalnet
   spring.datasource.username=root
   spring.datasource.password=TU_CLAVE
   ```

3. Reinicia Naturalnet. Al arrancar, copia el historial de `mensajes` de H2 a
   `mensaje_contacto` y registra la importación para evitar duplicados. Los
   formularios nuevos se guardan directamente en `mensaje_contacto`.

Puedes revisar los mensajes en MySQL Workbench con
`SELECT * FROM naturalnet.mensaje_contacto ORDER BY id DESC;`.

## Administración

Entra a `http://localhost:8081/admin` para consultar productos, mensajes y
opiniones, y agregar productos usando una imagen de `img/productos/`.
Las opiniones se consultan en H2 y los mensajes en MySQL.

En **Inventario** puedes registrar entradas y ventas por producto. El resumen
muestra las ventas registradas, las unidades vendidas, el stock disponible y
los productos agotados. Los movimientos se guardan en H2 y se asocian al
catálogo activo. Los productos empiezan con cero existencias hasta registrar
la primera entrada.

Para entrar a Admin, usa el correo de `admin.correo` y la clave de
`data/admin.clave`. La sesión vence a los 30 minutos. El enlace **Admin** del
menú abre el servidor Java en el puerto 8081, incluso desde Live Server.

Cada ingreso válido solicita una notificación al correo del propietario. El
aviso se envía en segundo plano y Admin abre aunque el correo esté desactivado
o el proveedor no responda. Configura SMTP sobre TLS en `local.properties`.
Para Gmail usa una [contraseña de aplicación](https://support.google.com/accounts/answer/185833).

```properties
admin.correo=tu.correo@gmail.com
admin.notificacion.correo=keilerserrano64@gmail.com
admin.smtp.host=smtp.gmail.com
admin.smtp.puerto=465
admin.smtp.usuario=tu.correo@gmail.com
admin.smtp.clave=
```

Los ajustes SMTP se aplican en el siguiente ingreso. Los cambios en el correo
o la clave de Admin se aplican al reiniciar Naturalnet. `local.properties` y
`data/admin.clave` están excluidos de Git.

Si la cuenta del sitio tiene estos permisos, el catálogo público y Admin
utilizan MySQL. Ejecuta las sentencias con una cuenta administradora y sustituye
el usuario si configuraste uno distinto.

```sql
GRANT SELECT ON naturalnet.categoria TO 'naturalnet_soporte'@'localhost';
GRANT SELECT, INSERT ON naturalnet.producto TO 'naturalnet_soporte'@'localhost';
```

Puedes usar H2 para el catálogo con `naturalnet.catalogo.mysql=false` en
`local.properties`. Al cambiar de base revisa los productos agregados en H2
para trasladarlos antes de activar el catálogo MySQL.

## Estructura

```
index.html            Inicio
views/                Productos, Autor, Soporte y Perfil/Opiniones
css/                  Un archivo por página + main.css (menú, formularios) y layout.css
img/                  Imágenes del sitio y de los productos
src/main/java/        Servidor Java y componentes preparados para Spring
data/                 Catálogo inicial y base de datos local
pom.xml               Compilación y dependencia de H2
iniciar.bat           Compila y arranca en Windows
```
