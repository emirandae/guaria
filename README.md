# Guaria Mercado Artesanal

Tienda en línea de artesanía y productos de pequeños productores de Costa Rica.
Proyecto del curso **Desarrollo de Aplicaciones Web y Patrones**, Universidad Fidélitas.

- **Estudiante:** Emilio José Miranda Elizondo
- **Entrega:** Segundo avance, programación parcial (11 de 18 historias de usuario, 61 %)
- **Tecnología:** Java, Spring Boot 4.1.1, Spring MVC, Spring Data JPA, Spring Security, Thymeleaf, Bootstrap 5 y MySQL

## Historias de usuario implementadas

| Historia | Qué se puede probar | Dónde |
|---|---|---|
| HU-01 Explorar por categoría | Menú de categorías, tarjetas con foto, precio en colones, artesano y provincia, páginas de 12 | `/`, `/catalogo?categoria=ceramica` |
| HU-02 Buscar | Búsqueda desde 2 caracteres, hasta 5 sugerencias mientras se escribe, mensaje y categorías si no hay resultados | Buscador del encabezado |
| HU-03 Filtrar y ordenar | Provincias, rango de precio, solo disponibles, cantidad de resultados, «Limpiar filtros», orden por novedad, precio o calificación sin perder los filtros | `/catalogo` |
| HU-04 Detalle del producto | Hasta 5 fotos, precio con IVA, descripción, materiales, medidas, artesano y comunidad, «Quedan X unidades», «Agotado» con el botón desactivado | `/producto/1`, `/producto/8` |
| HU-05 Conocer al artesano | Enlace al perfil desde el detalle; foto, taller, cantón, provincia, técnica, historia y productos | `/artesano/1` |
| HU-06 Crear cuenta | Nombre, correo, teléfono y contraseña (8+ caracteres, una mayúscula, un número) con errores junto a cada campo; correo de verificación; correo ya registrado ofrece ingresar | `/login` |
| HU-07 Ingresar y recuperar contraseña | Ingreso con correo; 5 intentos fallidos bloquean la cuenta 15 minutos; enlace de recuperación que vence en 30 minutos; el carrito queda guardado | `/login`, `/registro/recordar` |
| HU-08 Carrito | Agregar con confirmación y contador; cambiar cantidades o eliminar recalcula subtotal, IVA y total; la cantidad se limita al stock con aviso | `/carrito/listado` |
| HU-13 Favoritos | Corazón en las tarjetas y en el detalle; sin sesión pide ingresar; aviso por correo cuando un favorito agotado vuelve a tener stock | `/favorito/listado` |
| HU-16 Productos e inventario | Crear y editar con validación de nombre, precio mayor a ₡0, categoría, artesano y al menos una foto; «Stock bajo»; activar o desactivar sin borrar | `/admin/producto/listado` |
| HU-18 Artesanos | Registrar y editar perfiles; asociar productos desde la lista «Artesano»; no permite eliminar si tiene productos activos | `/admin/artesano/listado` |

Pendiente para el tercer avance: entrega y pago (HU-09 a HU-12), calificaciones (HU-14), regalo (HU-15),
pedidos y pagos SINPE (HU-17) y el descuento automático del stock al pagar un pedido (segundo criterio de HU-16).

## Cómo ejecutarlo

1. **Base de datos.** Abra MySQL Workbench con un usuario administrador (root) y ejecute
   `src/main/resources/creaTablas.sql`. El script crea la base `guaria`, el usuario de la aplicación
   `usuario_guaria` y los datos de ejemplo: 6 categorías, 12 talleres y 44 productos con sus fotos.
2. **Proyecto.** Abra la carpeta en NetBeans (o cualquier IDE con Maven) y ejecute *Run*.
   La clase principal es `com.guaria.GuariaApplication`.
3. Abra **http://localhost** en el navegador. Si el puerto 80 está ocupado, cambie `server.port` en
   `application.properties` (por ejemplo a 8080) y use http://localhost:8080.

La clave de la base de datos está en `application.properties` y se puede cambiar con la variable de
ambiente `DB_PASSWORD`.

### Usuarios de prueba

Todos usan la contraseña **Guaria2026**.

| Correo | Roles | Para probar |
|---|---|---|
| admin@guaria.cr | ADMIN, VENDEDOR, USER | Todo, incluido «Usuarios y roles» |
| vendedor@guaria.cr | VENDEDOR, USER | Panel de productos y artesanos (no ve «Usuarios y roles») |
| cliente@guaria.cr | USER | Carrito guardado con 3 productos y 4 favoritos |
| monica@correo.com | USER | Cuenta sin verificar: muestra el aviso y permite reenviar la activación |

## Seguridad y roles

Spring Security lee las reglas de la tabla `ruta` al iniciar (como en el proyecto de la tienda):

- **ADMIN:** `/admin/usuario/**` (usuarios y roles).
- **VENDEDOR:** `/admin/**` (productos, inventario y artesanos).
- **USER:** `/carrito/**` y `/favorito/**`.
- **Públicas:** inicio, catálogo, detalle, artesanos, registro, ingreso, estilos e imágenes.

El ingreso es con el correo. Las contraseñas se guardan con BCrypt. Después de 5 intentos fallidos la
cuenta se bloquea 15 minutos (`LoginFallidoHandler`). Estos valores, el IVA, el monto para el envío gratis
y los 12 productos por página están en la tabla `constante`.

## Correo (modo demostración)

Con `guaria.correo.habilitado=false` (valor por defecto) los correos de verificación, recuperación y aviso
de favoritos se escriben en la consola de NetBeans, y los enlaces de activación y recuperación se muestran
en pantalla en un recuadro amarillo, para poder probar todo sin configurar un servidor de correo.
Para enviarlos de verdad, complete las líneas `spring.mail.*` de `application.properties` (por ejemplo con
una contraseña de aplicación de Gmail) y cambie `guaria.correo.habilitado=true`.

## Fotos

Las fotos que se suben desde el panel se guardan en la carpeta `uploads/` del proyecto y se publican en
`/uploads/**`. Opcionalmente se pueden subir a Firebase Storage como en el proyecto de la tienda:
`firebase.habilitado=true`, el JSON de la cuenta de servicio en `src/main/resources/firebase/` (excluido de
Git) y los datos del bucket. Las imágenes de los datos de ejemplo son ilustraciones SVG en `static/img/`.

## Estructura

```
src/main/java/com/guaria
├── GuariaApplication.java      clase principal
├── ProjectConfig.java          MVC, idioma, mensajes y seguridad (rutas desde la base)
├── StorageConfig.java          Firebase Storage (opcional)
├── domain/                     entidades JPA
├── dto/                        formularios, filtros y resultados para las vistas
├── repository/                 repositorios Spring Data (consultas derivadas y JPQL)
├── service/                    reglas del negocio
├── seguridad/                  manejo del ingreso exitoso y fallido
└── controller/                 controladores públicos y del panel (/admin)
src/main/resources
├── creaTablas.sql              script de la base de datos
├── application.properties
├── messages.properties         textos de la interfaz
├── static/                     css, js, imágenes
└── templates/                  vistas Thymeleaf (general/fragmentos.html con encabezado, pie y tarjetas)
```
