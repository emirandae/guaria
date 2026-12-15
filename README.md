# Guaria Mercado Artesanal

Tienda en línea de artesanía y productos de pequeños productores de Costa Rica.
Proyecto del curso **Desarrollo de Aplicaciones Web y Patrones**, Universidad Fidélitas.

- **Estudiante:** Emilio José Miranda Elizondo
- **Entrega:** Proyecto final, programación completa (18 de 18 historias de usuario)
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

### Historias de la entrega final

| Historia | Qué se puede probar | Dónde |
|---|---|---|
| HU-09 Método de entrega | Envío por Correos de Costa Rica (₡2 500 en los 31 cantones de la GAM, ₡3 500 fuera) o retiro gratis en Sarchí con dirección y horario; envío gratis desde ₡40 000; tiempo estimado de 2 a 3 o de 3 a 5 días hábiles; el costo cambia al elegir el cantón | `/pedido/pago` |
| HU-10 Pago con tarjeta o SINPE Móvil | Pasarela de tarjetas simulada (Luhn, vencimiento, CVV); si el banco rechaza se ve el motivo y el carrito no cambia; SINPE muestra número, monto exacto y código de pedido; al registrar el comprobante el pedido pasa a «Pago en revisión» y los productos se apartan 24 horas | `/pedido/pago`, `/pedido/{id}/sinpe` |
| HU-11 Confirmación y comprobante electrónico | Pantalla de confirmación con número y resumen; factura electrónica (cédula física de 9 dígitos o jurídica de 10) o tiquete electrónico, en PDF y XML, por correo y para descargar | `/pedido/{id}/confirmacion` |
| HU-12 Mis pedidos | Pedidos del más reciente al más antiguo con fecha, total y estado; línea de tiempo; número de guía cuando está «Enviado»; correo en cada cambio de estado | `/pedido/listado` |
| HU-14 Calificaciones | Solo quien recibió el producto puede dar de 1 a 5 estrellas y un comentario de hasta 500 caracteres, una vez por producto; promedio, cantidad, barras por estrella y reseñas más recientes primero | `/producto/2#resenas` con cliente@guaria.cr |
| HU-15 Regalo | «Empacar para regalo» suma ₡1 500; mensaje de hasta 200 caracteres con contador; el comprobante del paquete no muestra precios | `/carrito/listado`, `/admin/pedido/{id}/paquete` |
| HU-16 (segundo criterio) | El inventario se descuenta al aprobarse la tarjeta o al registrar el comprobante SINPE, y vuelve si el pago se rechaza o vence | Panel de productos |
| HU-17 Pedidos y pagos SINPE | Filtro por estado con «Pago en revisión» primero; confirmar solo si los montos coinciden; rechazar exige el motivo; los pagos no verificados en 24 horas se cancelan solos (tarea programada cada 10 minutos); «Enviado» exige la guía de Correos con su dígito verificador (estándar S10, por ejemplo RR123456785CR) | `/admin/pedido/listado` |

## Cómo ejecutarlo

1. **Base de datos.** Abra MySQL Workbench con un usuario administrador (root) y ejecute
   `src/main/resources/creaTablas.sql`. El script crea la base `guaria`, el usuario de la aplicación
   `usuario_guaria` y los datos de ejemplo: 6 categorías, 12 talleres, 44 productos con sus fotos,
   23 pedidos en todos los estados y 24 reseñas. Las fechas de los pedidos se calculan a partir del momento
   en que se ejecuta el script, así que conviene ejecutarlo de nuevo antes de cada demostración.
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
| mariana.quesada@ejemplo.test y otros 7 clientes `@ejemplo.test` | USER | Dueños de los pedidos y reseñas de ejemplo (el dominio `.test` no existe, así que nunca reciben correos reales) |

### Cómo probar la compra

- **Tarjetas de prueba** (cualquier nombre, un vencimiento futuro como 12/28 y CVV 123):

  | Número | Resultado |
  |---|---|
  | 4242 4242 4242 4242 (Visa) | Aprobada |
  | 5555 5555 5555 4444 (Mastercard) | Aprobada |
  | 4000 0000 0000 9995 | Rechazada: fondos insuficientes |
  | 4000 0000 0000 0002 | Rechazada por el banco |
  | 4000 0000 0000 0069 | Rechazada: tarjeta vencida |

  Solo se guardan la marca y los últimos 4 dígitos. La pasarela es una simulación para el curso.
- **SINPE Móvil:** al confirmar el pedido se muestra el número de la tienda (8888-0000, en la tabla
  `constante`), el monto y el código. Cualquier número de comprobante de 6 a 25 dígitos sirve para la prueba.
- **Panel de pedidos** con admin@guaria.cr: GUA-10476 tiene los montos correctos (se puede confirmar),
  GUA-10479 trae ₡1 000 de menos (solo se puede rechazar) y GUA-10481 es un regalo con mensaje
  (ver «Comprobante del paquete»).
- **Calificar:** cliente@guaria.cr recibió el pedido GUA-10105, así que puede calificar la vasija
  `/producto/2`. Si se marca como entregado el pedido GUA-10391, también puede calificar esos productos.

## Seguridad y roles

Spring Security lee las reglas de la tabla `ruta` al iniciar (como en el proyecto de la tienda):

- **ADMIN:** `/admin/usuario/**` (usuarios y roles).
- **VENDEDOR:** `/admin/**` (productos, inventario y artesanos).
- **USER:** `/carrito/**`, `/favorito/**`, `/pedido/**` y `/resena/**`. Cada cliente solo puede ver y
  descargar sus propios pedidos; los de otra persona responden 404.
- **Públicas:** inicio, catálogo, detalle, artesanos, registro, ingreso, estilos e imágenes.

El ingreso es con el correo. Las contraseñas se guardan con BCrypt. Después de 5 intentos fallidos la
cuenta se bloquea 15 minutos (`LoginFallidoHandler`). Estos valores, el IVA, el monto para el envío gratis,
los costos de envío y de regalo, el número de SINPE Móvil, las 24 horas de verificación y los 12 productos
por página están en la tabla `constante`.

Para evitar que dos clientes compren la última unidad al mismo tiempo, el inventario se descuenta dentro de
una transacción con bloqueo de la fila del producto (`PESSIMISTIC_WRITE`).

## Correo (modo demostración)

Con `guaria.correo.habilitado=false` (valor por defecto) los correos de verificación, recuperación, aviso
de favoritos y cambios de estado de los pedidos se escriben en la consola de NetBeans (con el nombre y tamaño
de la factura o el tiquete adjuntos), y los enlaces de activación y recuperación se muestran en pantalla en un
recuadro amarillo, para poder probar todo sin configurar un servidor de correo.

La factura y el tiquete electrónicos siguen la estructura de los comprobantes v4.4 del Ministerio de Hacienda
(clave numérica de 50 dígitos, consecutivo de 20 y XML), pero son una simulación académica: no se firman ni
se envían a Hacienda y así lo indican el PDF y el XML.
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
├── controller/                 controladores públicos y del panel (/admin)
└── service/TareasProgramadas   cancela cada 10 minutos los pagos SINPE vencidos
src/main/resources
├── creaTablas.sql              script de la base de datos
├── application.properties
├── messages.properties         textos de la interfaz
├── static/                     css, js, imágenes
└── templates/                  vistas Thymeleaf (general/fragmentos.html con encabezado, pie y tarjetas)
```

## Video de la presentación

Enlace al video: *(agregar aquí el enlace de YouTube o de OneDrive antes de entregar)*
