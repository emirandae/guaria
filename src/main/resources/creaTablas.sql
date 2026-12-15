/*
  Script de creación de la base de datos de Guaria Mercado Artesanal
  Curso: Desarrollo de Aplicaciones Web y Patrones · Universidad Fidélitas
  Autor: Emilio José Miranda Elizondo

  Crea el esquema, el usuario de la aplicación, las tablas y los datos de
  ejemplo. Las contraseñas de los usuarios de prueba están cifradas con
  BCrypt; la clave de todos los usuarios de prueba es: Guaria2026
*/

-- Los textos del script van en UTF-8 (tildes, eñes y el símbolo ₡)
SET NAMES utf8mb4;

-- Sección de administración (ejecutar una vez en un entorno de desarrollo)
drop database if exists guaria;
drop user if exists usuario_guaria;

-- Creación del esquema
CREATE DATABASE guaria
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

-- Usuario de la aplicación (la misma clave está en application.properties)
create user 'usuario_guaria'@'%' identified by 'Guar1a_Clave.';

-- Solo los permisos que la aplicación necesita
grant select, insert, update, delete on guaria.* to 'usuario_guaria'@'%';
flush privileges;

use guaria;

-- --- Sección de creación de tablas ---

-- Categorías del catálogo (HU-01)
create table categoria (
  id_categoria INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(50) NOT NULL,
  slug VARCHAR(50) NOT NULL,
  prefijo CHAR(3) NOT NULL,
  descripcion VARCHAR(255),
  ruta_imagen VARCHAR(1024),
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_categoria),
  UNIQUE (nombre),
  UNIQUE (slug))
  ENGINE = InnoDB;

-- Perfiles de los artesanos o talleres (HU-05, HU-18)
create table artesano (
  id_artesano INT NOT NULL AUTO_INCREMENT,
  nombre_taller VARCHAR(80) NOT NULL,
  responsable VARCHAR(120),
  provincia VARCHAR(20) NOT NULL,
  canton VARCHAR(50) NOT NULL,
  comunidad VARCHAR(80),
  tecnica VARCHAR(120) NOT NULL,
  historia TEXT NOT NULL,
  ruta_imagen VARCHAR(1024),
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_artesano),
  UNIQUE (nombre_taller),
  CHECK (provincia IN ('San José','Alajuela','Cartago','Heredia','Guanacaste','Puntarenas','Limón')),
  INDEX ndx_provincia (provincia))
  ENGINE = InnoDB;

-- Productos (HU-01 a HU-04, HU-16)
create table producto (
  id_producto INT NOT NULL AUTO_INCREMENT,
  id_categoria INT NOT NULL,
  id_artesano INT NOT NULL,
  nombre VARCHAR(80) NOT NULL,
  descripcion TEXT,
  materiales VARCHAR(255),
  medidas VARCHAR(120),
  precio DECIMAL(12,2) NOT NULL CHECK (precio > 0),
  existencias INT UNSIGNED NOT NULL DEFAULT 0,
  calificacion DECIMAL(2,1) NOT NULL DEFAULT 0 CHECK (calificacion BETWEEN 0 AND 5),
  num_resenas INT UNSIGNED NOT NULL DEFAULT 0,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_producto),
  INDEX ndx_nombre (nombre),
  FOREIGN KEY fk_producto_categoria (id_categoria) REFERENCES categoria(id_categoria),
  FOREIGN KEY fk_producto_artesano (id_artesano) REFERENCES artesano(id_artesano))
  ENGINE = InnoDB;

-- Fotos de cada producto, hasta 5 (HU-04, HU-16)
create table producto_imagen (
  id_imagen INT NOT NULL AUTO_INCREMENT,
  id_producto INT NOT NULL,
  ruta_imagen VARCHAR(1024) NOT NULL,
  orden TINYINT UNSIGNED NOT NULL DEFAULT 1,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_imagen),
  FOREIGN KEY fk_imagen_producto (id_producto) REFERENCES producto(id_producto) ON DELETE CASCADE)
  ENGINE = InnoDB;

-- Usuarios: el ingreso es con el correo (HU-06, HU-07)
CREATE TABLE usuario (
  id_usuario INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(80) NOT NULL,
  correo VARCHAR(75) NOT NULL,
  telefono VARCHAR(8) NULL,
  password VARCHAR(512) NOT NULL,
  activo BOOLEAN NOT NULL DEFAULT FALSE,
  intentos_fallidos INT NOT NULL DEFAULT 0,
  bloqueado_hasta DATETIME NULL,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_usuario),
  UNIQUE (correo),
  CHECK (correo REGEXP '^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$'),
  CHECK (telefono IS NULL OR telefono REGEXP '^[0-9]{8}$'))
  ENGINE = InnoDB;

-- Enlaces de un solo uso: activación de la cuenta (24 h) y recuperación de la contraseña (30 min)
CREATE TABLE token (
  id_token INT NOT NULL AUTO_INCREMENT,
  id_usuario INT NOT NULL,
  tipo ENUM('ACTIVACION', 'RECUPERACION') NOT NULL,
  valor VARCHAR(64) NOT NULL,
  expira DATETIME NOT NULL,
  usado BOOLEAN NOT NULL DEFAULT FALSE,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_token),
  UNIQUE (valor),
  FOREIGN KEY fk_token_usuario (id_usuario) REFERENCES usuario(id_usuario))
  ENGINE = InnoDB;

-- Carrito guardado de cada cliente (HU-07, HU-08)
CREATE TABLE carrito_item (
  id_item INT NOT NULL AUTO_INCREMENT,
  id_usuario INT NOT NULL,
  id_producto INT NOT NULL,
  cantidad INT UNSIGNED NOT NULL CHECK (cantidad > 0),
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_item),
  UNIQUE (id_usuario, id_producto),
  FOREIGN KEY fk_carrito_usuario (id_usuario) REFERENCES usuario(id_usuario),
  FOREIGN KEY fk_carrito_producto (id_producto) REFERENCES producto(id_producto))
  ENGINE = InnoDB;

-- Lista de favoritos de cada cliente (HU-13)
CREATE TABLE favorito (
  id_favorito INT NOT NULL AUTO_INCREMENT,
  id_usuario INT NOT NULL,
  id_producto INT NOT NULL,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_favorito),
  UNIQUE (id_usuario, id_producto),
  FOREIGN KEY fk_favorito_usuario (id_usuario) REFERENCES usuario(id_usuario),
  FOREIGN KEY fk_favorito_producto (id_producto) REFERENCES producto(id_producto))
  ENGINE = InnoDB;

-- Pedidos (HU-09 a HU-12, HU-15, HU-17). Los montos incluyen el IVA.
-- El número del pedido que ve el cliente es GUA- más el id (GUA-10482).
CREATE TABLE pedido (
  id_pedido INT NOT NULL AUTO_INCREMENT,
  id_usuario INT NOT NULL,
  estado ENUM('RECIBIDO','PAGO_EN_REVISION','PAGADO','EN_PREPARACION','ENVIADO','ENTREGADO','CANCELADO') NOT NULL DEFAULT 'RECIBIDO',
  metodo_entrega ENUM('ENVIO','RETIRO') NOT NULL,
  destinatario VARCHAR(80) NOT NULL,
  telefono VARCHAR(8) NULL,
  provincia VARCHAR(20) NULL,
  canton VARCHAR(50) NULL,
  distrito VARCHAR(50) NULL,
  otras_senas VARCHAR(255) NULL,
  en_gam BOOLEAN NOT NULL DEFAULT TRUE,
  costo_envio DECIMAL(12,2) NOT NULL DEFAULT 0,
  regalo BOOLEAN NOT NULL DEFAULT FALSE,
  mensaje_regalo VARCHAR(200) NULL,
  costo_regalo DECIMAL(12,2) NOT NULL DEFAULT 0,
  total_productos DECIMAL(12,2) NOT NULL,
  total DECIMAL(12,2) NOT NULL,
  iva DECIMAL(12,2) NOT NULL,
  metodo_pago ENUM('TARJETA','SINPE') NOT NULL,
  tarjeta_marca VARCHAR(20) NULL,
  tarjeta_ultimos CHAR(4) NULL,
  sinpe_comprobante VARCHAR(25) NULL,
  sinpe_monto DECIMAL(12,2) NULL,
  apartado_hasta DATETIME NULL,
  motivo_rechazo VARCHAR(255) NULL,
  numero_guia VARCHAR(20) NULL,
  fecha_pago DATETIME NULL,
  tipo_cedula ENUM('FISICA','JURIDICA') NULL,
  cedula VARCHAR(10) NULL,
  nombre_factura VARCHAR(100) NULL,
  clave_comprobante CHAR(50) NULL,
  consecutivo CHAR(20) NULL,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_pedido),
  INDEX ndx_pedido_estado (estado),
  CHECK (total > 0),
  CHECK (metodo_entrega = 'RETIRO' OR (provincia IS NOT NULL AND canton IS NOT NULL AND distrito IS NOT NULL)),
  CHECK (cedula IS NULL OR (tipo_cedula = 'FISICA' AND cedula REGEXP '^[0-9]{9}$') OR (tipo_cedula = 'JURIDICA' AND cedula REGEXP '^[0-9]{10}$')),
  FOREIGN KEY fk_pedido_usuario (id_usuario) REFERENCES usuario(id_usuario))
  ENGINE = InnoDB;

-- Productos de cada pedido, con el nombre y el precio al momento de la compra
CREATE TABLE pedido_linea (
  id_linea INT NOT NULL AUTO_INCREMENT,
  id_pedido INT NOT NULL,
  id_producto INT NOT NULL,
  nombre VARCHAR(80) NOT NULL,
  precio DECIMAL(12,2) NOT NULL CHECK (precio > 0),
  cantidad INT UNSIGNED NOT NULL CHECK (cantidad > 0),
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_linea),
  FOREIGN KEY fk_linea_pedido (id_pedido) REFERENCES pedido(id_pedido) ON DELETE CASCADE,
  FOREIGN KEY fk_linea_producto (id_producto) REFERENCES producto(id_producto))
  ENGINE = InnoDB;

-- Cambios de estado de cada pedido, para la línea de tiempo del cliente (HU-12)
CREATE TABLE pedido_historial (
  id_historial INT NOT NULL AUTO_INCREMENT,
  id_pedido INT NOT NULL,
  estado ENUM('RECIBIDO','PAGO_EN_REVISION','PAGADO','EN_PREPARACION','ENVIADO','ENTREGADO','CANCELADO') NOT NULL,
  nota VARCHAR(255) NULL,
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_historial),
  FOREIGN KEY fk_historial_pedido (id_pedido) REFERENCES pedido(id_pedido) ON DELETE CASCADE)
  ENGINE = InnoDB;

-- Reseñas de productos recibidos (HU-14): una por cliente y producto
CREATE TABLE resena (
  id_resena INT NOT NULL AUTO_INCREMENT,
  id_producto INT NOT NULL,
  id_usuario INT NOT NULL,
  id_pedido INT NOT NULL,
  estrellas TINYINT UNSIGNED NOT NULL CHECK (estrellas BETWEEN 1 AND 5),
  comentario VARCHAR(500) NULL,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_resena),
  UNIQUE (id_usuario, id_producto),
  INDEX ndx_resena_producto (id_producto),
  FOREIGN KEY fk_resena_producto (id_producto) REFERENCES producto(id_producto),
  FOREIGN KEY fk_resena_usuario (id_usuario) REFERENCES usuario(id_usuario),
  FOREIGN KEY fk_resena_pedido (id_pedido) REFERENCES pedido(id_pedido))
  ENGINE = InnoDB;

-- Tabla de roles
create table rol (
  id_rol INT NOT NULL AUTO_INCREMENT,
  rol VARCHAR(20) UNIQUE,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_rol))
  ENGINE = InnoDB;

-- Tabla de relación entre usuarios y roles
create table usuario_rol (
  id_usuario INT NOT NULL,
  id_rol INT NOT NULL,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_usuario, id_rol),
  FOREIGN KEY fk_usuarioRol_usuario (id_usuario) REFERENCES usuario(id_usuario),
  FOREIGN KEY fk_usuarioRol_rol (id_rol) REFERENCES rol(id_rol))
  ENGINE = InnoDB;

-- Tabla de rutas: define qué rol puede entrar a cada dirección del sitio
CREATE TABLE ruta (
  id_ruta INT AUTO_INCREMENT NOT NULL,
  ruta VARCHAR(255) NOT NULL,
  id_rol INT NULL,
  requiere_rol BOOLEAN NOT NULL DEFAULT TRUE,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CHECK (id_rol IS NOT NULL OR requiere_rol = FALSE),
  PRIMARY KEY (id_ruta),
  FOREIGN KEY (id_rol) REFERENCES rol(id_rol))
  ENGINE = InnoDB;

-- Tabla de constantes de la aplicación
CREATE TABLE constante (
  id_constante INT AUTO_INCREMENT NOT NULL,
  atributo VARCHAR(40) NOT NULL,
  valor VARCHAR(150) NOT NULL,
  fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_constante),
  UNIQUE (atributo))
  ENGINE = InnoDB;

-- --- Sección de inserción de datos ---

-- Categorías
INSERT INTO categoria (id_categoria, nombre, slug, prefijo, descripcion, ruta_imagen, activo) VALUES
(1, 'Café', 'cafe', 'CAF', 'Café de altura de Tarrazú y Los Santos, tostado por las mismas familias que lo cosechan.', '/img/categorias/cafe.svg', true),
(2, 'Cerámica', 'ceramica', 'CER', 'Piezas de barro hechas a mano, la mayoría en Guaitil y San Vicente de Nicoya con la técnica chorotega.', '/img/categorias/ceramica.svg', true),
(3, 'Madera', 'madera', 'MAD', 'Tallas, utensilios y carretas pintadas a mano en Sarchí y otros talleres del país.', '/img/categorias/madera.svg', true),
(4, 'Textiles', 'textiles', 'TEX', 'Bolsos, caminos de mesa y hamacas tejidos en telar de cintura por colectivos del sur.', '/img/categorias/textiles.svg', true),
(5, 'Chocolate y miel', 'chocolate-y-miel', 'CHO', 'Chocolate de cacao orgánico del Caribe y miel de bosque de pequeños apiarios.', '/img/categorias/chocolate-y-miel.svg', true),
(6, 'Cuidado natural', 'cuidado-natural', 'CUI', 'Jabones, bálsamos y aceites hechos en frío con ingredientes de la finca.', '/img/categorias/cuidado-natural.svg', true);

-- Artesanos
INSERT INTO artesano (id_artesano, nombre_taller, responsable, provincia, canton, comunidad, tecnica, historia, ruta_imagen, activo, fecha_creacion) VALUES
(1, 'Taller Barro Vivo', 'Doña Marielos Ruiz, sus dos hijas y su nieto', 'Guanacaste', 'Santa Cruz', 'Guaitil', 'Cerámica chorotega pulida con piedra', 'En Guaitil el barro se trabaja como lo hacían los pueblos chorotegas: se extrae en la zona, se moldea a mano, se pule con piedras de río y se decora con engobes de colores tierra. Doña Marielos aprendió el oficio de su madre y hoy lo enseña a su nieto.\n\nCada pieza se quema en horno de leña y lleva grabada la firma del taller en la base.', '/img/artesanos/a01.svg', true, DATE_SUB(NOW(), INTERVAL 20 MONTH)),
(2, 'Finca Doña Elsa', 'Elsa Naranjo y su familia', 'San José', 'Tarrazú', 'San Marcos', 'Café de altura tostado en la finca', 'La finca está a 1 700 metros sobre el nivel del mar. Doña Elsa cosecha a mano solo el grano maduro, lo seca al sol en patios de cemento y lo tuesta en pequeñas tandas para que cada bolsa llegue fresca.\n\nTres generaciones de la familia trabajan juntas en la cosecha de diciembre a febrero.', '/img/artesanos/a02.svg', true, DATE_SUB(NOW(), INTERVAL 19 MONTH)),
(3, 'Taller La Carreta Pintada', 'Óscar Quirós', 'Alajuela', 'Sarchí', 'Sarchí Norte', 'Pintura tradicional de carretas', 'Don Óscar pinta carretas desde los doce años. Usa pinceles de pelo fino y esmaltes de colores vivos para trazar las mandalas y flores que hicieron famosa a Sarchí.\n\nAdemás de carretas en miniatura, decora cajas, ruedas y piezas por encargo.', '/img/artesanos/a03.svg', true, DATE_SUB(NOW(), INTERVAL 17 MONTH)),
(4, 'Colectivo Telar del Sur', 'Rosa Lázaro y otras seis tejedoras', 'Puntarenas', 'Buenos Aires', 'Boruca', 'Telar de cintura y tallado en balsa', 'Las tejedoras de Boruca tiñen el algodón con plantas, caracol y barro, y lo tejen en telar de cintura. Los hombres de la comunidad tallan las máscaras de balsa que se usan en el Juego de los Diablitos.\n\nEl colectivo reparte las ganancias entre las familias que participan.', '/img/artesanos/a04.svg', true, DATE_SUB(NOW(), INTERVAL 16 MONTH)),
(5, 'Finca Cacao del Caribe', 'Ana Morales', 'Limón', 'Talamanca', 'Bribri', 'Chocolate de cacao orgánico', 'Ana fermenta y seca el cacao en la misma finca donde lo cosecha, bajo la sombra del bosque. Las barras se hacen con pocos ingredientes y sin conservantes.', '/img/artesanos/a05.svg', true, DATE_SUB(NOW(), INTERVAL 14 MONTH)),
(6, 'Apiario Nubes', 'Jorge Leitón', 'Puntarenas', 'Monteverde', 'Santa Elena', 'Miel de bosque nuboso', 'Jorge cuida 40 colmenas entre los robles de Monteverde. La miel se cosecha dos veces al año y se envasa sin calentar para conservar su sabor.', '/img/artesanos/a06.svg', true, DATE_SUB(NOW(), INTERVAL 13 MONTH)),
(7, 'Jabonería Raíz', 'Paula Villalobos', 'Heredia', 'Heredia', 'Barva', 'Jabones naturales en frío', 'Paula hace jabones con el método en frío, que conserva las propiedades de los aceites. Usa café, cacao, avena y hierbas de su huerta.', '/img/artesanos/a07.svg', true, DATE_SUB(NOW(), INTERVAL 12 MONTH)),
(8, 'Alfarería San Vicente', 'Familia Grijalba', 'Guanacaste', 'Nicoya', 'San Vicente', 'Cerámica chorotega', 'La familia Grijalba trabaja el barro desde hace cuatro generaciones. Sus piezas se reconocen por el engobe rojo y los motivos de jaguar y serpiente.', '/img/artesanos/a08.svg', true, DATE_SUB(NOW(), INTERVAL 11 MONTH)),
(9, 'Cerámica Las Tinajas', 'Hermanos Chavarría', 'Guanacaste', 'Santa Cruz', 'Guaitil', 'Cerámica de uso diario con greca chorotega', 'Los hermanos Chavarría hacen platos y tazas para el uso de todos los días, con la greca tradicional pintada a mano.', '/img/artesanos/a09.svg', true, DATE_SUB(NOW(), INTERVAL 10 MONTH)),
(10, 'Taller Tierra Fría', 'Luis Brenes', 'Cartago', 'Oreamuno', 'Cot', 'Cerámica esmaltada de alta temperatura', 'En las faldas del volcán Irazú, Luis combina el barro local con esmaltes de alta temperatura para hacer vajilla resistente al uso diario.', '/img/artesanos/a10.svg', true, DATE_SUB(NOW(), INTERVAL 9 MONTH)),
(11, 'Cerámica El Higuerón', 'Daniela Rojas', 'Alajuela', 'San Ramón', 'Piedades Norte', 'Cerámica esmaltada y engobes', 'Daniela aprendió cerámica en la universidad y volvió a su pueblo para abrir un taller donde también da clases a jóvenes de la comunidad.', '/img/artesanos/a11.svg', true, DATE_SUB(NOW(), INTERVAL 8 MONTH)),
(12, 'Ebanistería Cenízaro', 'Mauricio Elizondo', 'San José', 'Pérez Zeledón', 'San Isidro', 'Utensilios torneados en maderas recuperadas', 'Mauricio rescata árboles caídos de cenízaro, guanacaste y cedro, y los convierte en tablas, cucharas y chorreadores que duran toda la vida.', '/img/artesanos/a12.svg', true, DATE_SUB(NOW(), INTERVAL 7 MONTH));

-- Productos (los precios incluyen el IVA del 13 %)
INSERT INTO producto (id_producto, id_categoria, id_artesano, nombre, descripcion, materiales, medidas, precio, existencias, calificacion, num_resenas, activo, fecha_creacion) VALUES
(1, 2, 1, 'Taza de cerámica chorotega', 'Taza moldeada a mano con barro de Guaitil, pulida con piedra de río y decorada con grecas chorotegas en engobes minerales. Cada pieza es única: el diseño puede variar un poco. Lavar a mano; no apta para microondas.', 'Barro de Guaitil y engobes minerales', '9 cm de alto × 8 cm de diámetro · 300 ml · 320 g', 12000, 3, 4.8, 23, true, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(2, 2, 1, 'Vasija con motivo de jaguar', 'Vasija decorativa con un jaguar estilizado, símbolo de fuerza en la tradición chorotega. Pulida a mano con piedra de río.', 'Barro de Guaitil y engobes minerales', '22 cm de alto × 16 cm de diámetro', 28500, 6, 4.9, 17, true, DATE_SUB(NOW(), INTERVAL 12 DAY)),
(3, 2, 1, 'Jarra de barro pulido', 'Jarra para agua o refresco, con asa y pico moldeados a mano. Mantiene el agua fresca.', 'Barro de Guaitil', '20 cm de alto · 1 litro', 19500, 2, 4.7, 12, true, DATE_SUB(NOW(), INTERVAL 20 DAY)),
(4, 2, 1, 'Plato hondo con greca', 'Plato hondo para sopa o ensalada, con la greca chorotega pintada en el borde.', 'Barro de Guaitil y engobes minerales', '22 cm de diámetro × 5 cm de alto', 16500, 8, 4.6, 9, true, DATE_SUB(NOW(), INTERVAL 25 DAY)),
(5, 2, 1, 'Fuente para servir', 'Fuente ovalada para servir arroz, picadillos o frutas. Ideal para la mesa de fiesta.', 'Barro de Guaitil', '32 cm × 22 cm', 24500, 5, 4.8, 6, true, DATE_SUB(NOW(), INTERVAL 33 DAY)),
(6, 2, 1, 'Tinaja pequeña', 'Tinaja decorativa inspirada en las que se usaban para guardar agua y chicha.', 'Barro de Guaitil y engobes minerales', '28 cm de alto × 20 cm de diámetro', 31000, 3, 4.8, 8, true, DATE_SUB(NOW(), INTERVAL 40 DAY)),
(7, 2, 1, 'Juego de 4 posavasos de barro', 'Cuatro posavasos con diseños distintos: jaguar, colibrí, greca y sol.', 'Barro de Guaitil', '10 cm de diámetro c/u', 9500, 10, 4.5, 11, true, DATE_SUB(NOW(), INTERVAL 46 DAY)),
(8, 2, 1, 'Taza doble pared', 'Taza de doble pared que mantiene el café caliente y no quema las manos.', 'Barro de Guaitil', '10 cm de alto · 250 ml', 15000, 0, 4.7, 7, true, DATE_SUB(NOW(), INTERVAL 52 DAY)),
(9, 2, 9, 'Plato decorativo con greca', 'Plato para colgar en la pared o usar como centro de mesa, con greca pintada a mano.', 'Barro y engobes minerales', '26 cm de diámetro', 16000, 7, 4.6, 10, true, DATE_SUB(NOW(), INTERVAL 9 DAY)),
(10, 2, 9, 'Juego de 2 tazas espresso', 'Dos tazas pequeñas para café espresso o chorreado corto, con sus platitos.', 'Barro y engobes minerales', '6 cm de alto · 90 ml', 14000, 9, 4.5, 8, true, DATE_SUB(NOW(), INTERVAL 15 DAY)),
(11, 2, 8, 'Maceta con engobe rojo', 'Maceta con agujero de drenaje, ideal para suculentas y orquídeas pequeñas.', 'Barro de San Vicente', '15 cm de alto', 9800, 12, 4.4, 6, true, DATE_SUB(NOW(), INTERVAL 18 DAY)),
(12, 2, 8, 'Ocarina chorotega', 'Instrumento de viento en forma de ave que produce cinco notas. Incluye cordón para colgar.', 'Barro de San Vicente', '9 cm × 6 cm', 7500, 0, 4.9, 14, true, DATE_SUB(NOW(), INTERVAL 28 DAY)),
(13, 2, 8, 'Portavelas de barro calado', 'Portavelas con diseños calados que proyectan sombras sobre la pared.', 'Barro de San Vicente', '12 cm de alto', 8500, 6, 4.3, 5, true, DATE_SUB(NOW(), INTERVAL 36 DAY)),
(14, 2, 10, 'Taza con asa de rama', 'Taza esmaltada con un asa que imita una rama de roble. Apta para lavaplatos.', 'Gres esmaltado', '9 cm de alto · 280 ml', 11000, 5, 4.5, 7, true, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(15, 2, 10, 'Juego de 4 platos de postre', 'Cuatro platos de postre en tonos tierra, horneados a alta temperatura.', 'Gres esmaltado', '18 cm de diámetro c/u', 26000, 3, 4.7, 9, true, DATE_SUB(NOW(), INTERVAL 11 DAY)),
(16, 2, 11, 'Cuenco esmaltado verde', 'Cuenco para cereal, sopa o frutas, con esmalte verde que recuerda al bosque.', 'Cerámica esmaltada', '15 cm de diámetro', 13500, 4, 4.4, 5, true, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(17, 1, 2, 'Café de Tarrazú tostado medio, 340 g', 'Café de altura con notas de chocolate y naranja. Tueste medio, ideal para chorreador o cafetera de émbolo.', '100 % café arábica', '340 g · grano entero', 6500, 42, 4.9, 31, true, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(18, 1, 2, 'Café de Tarrazú tostado oscuro, 340 g', 'Tueste oscuro con cuerpo intenso y notas de cacao. Muy bueno para espresso.', '100 % café arábica', '340 g · grano entero', 6500, 25, 4.7, 18, true, DATE_SUB(NOW(), INTERVAL 8 DAY)),
(19, 1, 2, 'Café en grano proceso miel, 500 g', 'El grano se seca con parte de su miel, lo que le da un dulzor natural y notas de frutas.', '100 % café arábica', '500 g · grano entero', 9500, 18, 4.8, 12, true, DATE_SUB(NOW(), INTERVAL 14 DAY)),
(20, 1, 2, 'Café molido para chorreador, 250 g', 'Molido a la medida justa para el chorreador tradicional.', '100 % café arábica', '250 g · molido medio', 4800, 30, 4.6, 15, true, DATE_SUB(NOW(), INTERVAL 21 DAY)),
(21, 1, 12, 'Chorreador de cenízaro con bolsita', 'Chorreador tradicional hecho con madera recuperada, con dos bolsitas de tela de repuesto.', 'Madera de cenízaro y tela de algodón', '25 cm de alto', 14500, 6, 4.8, 9, true, DATE_SUB(NOW(), INTERVAL 30 DAY)),
(22, 1, 2, 'Café natural de Los Santos, 340 g', 'Café de proceso natural, secado con la fruta entera. Notas de mora y vino tinto.', '100 % café arábica', '340 g · grano entero', 7200, 0, 4.8, 10, true, DATE_SUB(NOW(), INTERVAL 38 DAY)),
(23, 3, 3, 'Carreta de Sarchí en miniatura', 'Réplica de la carreta típica, pintada a mano con las mandalas de colores de Sarchí.', 'Madera de cedro y esmaltes', '18 cm de largo × 10 cm de alto', 15500, 9, 4.8, 20, true, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(24, 3, 12, 'Tabla de picar de cenízaro', 'Tabla resistente de una sola pieza, terminada con aceite apto para alimentos.', 'Madera de cenízaro con aceite mineral', '40 cm × 25 cm × 2 cm', 18500, 7, 4.7, 11, true, DATE_SUB(NOW(), INTERVAL 13 DAY)),
(25, 3, 4, 'Máscara boruca tallada', 'Máscara tallada y pintada a mano, como las que se usan en el Juego de los Diablitos de Boruca.', 'Madera de balsa y pintura acrílica', '35 cm × 22 cm', 45000, 0, 4.9, 8, true, DATE_SUB(NOW(), INTERVAL 24 DAY)),
(26, 3, 3, 'Rueda de carreta decorativa', 'Rueda pintada a mano para colgar en la pared.', 'Madera de cedro y esmaltes', '40 cm de diámetro', 22000, 4, 4.6, 6, true, DATE_SUB(NOW(), INTERVAL 31 DAY)),
(27, 3, 12, 'Juego de cucharas de guanacaste', 'Cuchara, espátula y cucharón tallados en una sola pieza.', 'Madera de guanacaste', '3 piezas de 25 a 30 cm', 8900, 15, 4.5, 9, true, DATE_SUB(NOW(), INTERVAL 42 DAY)),
(28, 3, 3, 'Caja pintada con motivos de carreta', 'Caja con tapa para guardar joyas o recuerdos.', 'Madera de cedro y esmaltes', '15 cm × 10 cm × 8 cm', 12500, 2, 4.7, 5, true, DATE_SUB(NOW(), INTERVAL 48 DAY)),
(29, 4, 4, 'Bolso tejido en telar', 'Bolso amplio tejido en telar de cintura, con forro interior y bolsillo.', 'Algodón teñido con tintes naturales', '35 cm × 30 cm · asa de 60 cm', 24000, 1, 4.7, 13, true, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(30, 4, 4, 'Camino de mesa de algodón teñido', 'Camino de mesa con franjas en tonos índigo y tierra.', 'Algodón teñido con añil y barro', '180 cm × 35 cm', 19500, 5, 4.6, 7, true, DATE_SUB(NOW(), INTERVAL 16 DAY)),
(31, 4, 4, 'Cartera pequeña con diseño boruca', 'Cartera para monedas o cosméticos con diseño geométrico boruca.', 'Algodón y cierre metálico', '20 cm × 12 cm', 11500, 8, 4.5, 6, true, DATE_SUB(NOW(), INTERVAL 27 DAY)),
(32, 4, 4, 'Hamaca de algodón', 'Hamaca tejida a mano, con cuerdas reforzadas en los extremos.', 'Algodón grueso', '2,2 m de largo · soporta 120 kg', 38000, 3, 4.8, 9, true, DATE_SUB(NOW(), INTERVAL 35 DAY)),
(33, 4, 4, 'Cojín tejido con tintes naturales', 'Funda tejida en telar con relleno incluido.', 'Algodón y relleno de fibra', '40 cm × 40 cm', 16000, 6, 4.4, 4, true, DATE_SUB(NOW(), INTERVAL 45 DAY)),
(34, 5, 5, 'Chocolate 70 % de Talamanca, 100 g', 'Barra de chocolate oscuro con notas de frutos rojos. Sin conservantes.', 'Cacao orgánico y azúcar de caña', '100 g', 3800, 60, 4.8, 26, true, DATE_SUB(NOW(), INTERVAL 7 DAY)),
(35, 5, 5, 'Chocolate con café, 100 g', 'Chocolate oscuro con café molido de Tarrazú.', 'Cacao orgánico, café y azúcar de caña', '100 g', 4200, 35, 4.7, 14, true, DATE_SUB(NOW(), INTERVAL 17 DAY)),
(36, 5, 5, 'Nibs de cacao tostado, 200 g', 'Trocitos de cacao tostado para agregar a batidos, granola o repostería.', 'Cacao orgánico', '200 g', 5200, 20, 4.6, 8, true, DATE_SUB(NOW(), INTERVAL 29 DAY)),
(37, 5, 6, 'Miel de bosque de Monteverde, 500 g', 'Miel oscura de flores del bosque nuboso, envasada sin calentar.', 'Miel cruda', '500 g · frasco de vidrio', 7800, 14, 4.9, 19, true, DATE_SUB(NOW(), INTERVAL 10 DAY)),
(38, 5, 6, 'Miel cremada con canela, 250 g', 'Miel batida hasta lograr una textura suave para untar.', 'Miel cruda y canela', '250 g', 5600, 3, 4.7, 9, true, DATE_SUB(NOW(), INTERVAL 22 DAY)),
(39, 5, 6, 'Panal de miel en caja, 300 g', 'Trozo de panal natural en caja de madera, tal como sale de la colmena.', 'Panal de abeja', '300 g', 9200, 0, 4.8, 6, true, DATE_SUB(NOW(), INTERVAL 37 DAY)),
(40, 6, 7, 'Jabón de café y avena', 'Jabón exfoliante suave, hecho con café de Heredia.', 'Aceite de coco, café y avena', '110 g', 3200, 25, 4.6, 12, false, DATE_SUB(NOW(), INTERVAL 44 DAY)),
(41, 6, 7, 'Jabón de cacao y miel', 'Jabón humectante para piel seca.', 'Manteca de cacao, miel y aceite de oliva', '110 g', 3200, 30, 4.7, 10, true, DATE_SUB(NOW(), INTERVAL 19 DAY)),
(42, 6, 7, 'Bálsamo de labios de cera de abeja', 'Bálsamo natural sin perfume añadido.', 'Cera de abeja y aceite de coco', '10 g', 2800, 40, 4.5, 8, true, DATE_SUB(NOW(), INTERVAL 26 DAY)),
(43, 6, 7, 'Aceite corporal de coco y vainilla', 'Aceite ligero para después del baño, con aroma suave a vainilla.', 'Aceite de coco y vainilla', '120 ml', 6500, 10, 4.6, 5, true, DATE_SUB(NOW(), INTERVAL 34 DAY)),
(44, 6, 7, 'Sales de baño con hierbas', 'Sales para baño de pies o tina con hierbas secas de la huerta.', 'Sal marina, romero y lavanda', '250 g', 4500, 2, 4.4, 4, true, DATE_SUB(NOW(), INTERVAL 41 DAY));

-- Fotos de los productos
INSERT INTO producto_imagen (id_producto, ruta_imagen, orden) VALUES
(1, '/img/productos/p01-1.svg', 1),
(1, '/img/productos/p01-2.svg', 2),
(1, '/img/productos/p01-3.svg', 3),
(1, '/img/productos/p01-4.svg', 4),
(1, '/img/productos/p01-5.svg', 5),
(2, '/img/productos/p02-1.svg', 1),
(2, '/img/productos/p02-2.svg', 2),
(3, '/img/productos/p03-1.svg', 1),
(4, '/img/productos/p04-1.svg', 1),
(5, '/img/productos/p05-1.svg', 1),
(6, '/img/productos/p06-1.svg', 1),
(7, '/img/productos/p07-1.svg', 1),
(8, '/img/productos/p08-1.svg', 1),
(9, '/img/productos/p09-1.svg', 1),
(10, '/img/productos/p10-1.svg', 1),
(11, '/img/productos/p11-1.svg', 1),
(12, '/img/productos/p12-1.svg', 1),
(13, '/img/productos/p13-1.svg', 1),
(14, '/img/productos/p14-1.svg', 1),
(15, '/img/productos/p15-1.svg', 1),
(16, '/img/productos/p16-1.svg', 1),
(17, '/img/productos/p17-1.svg', 1),
(17, '/img/productos/p17-2.svg', 2),
(18, '/img/productos/p18-1.svg', 1),
(19, '/img/productos/p19-1.svg', 1),
(20, '/img/productos/p20-1.svg', 1),
(21, '/img/productos/p21-1.svg', 1),
(22, '/img/productos/p22-1.svg', 1),
(23, '/img/productos/p23-1.svg', 1),
(23, '/img/productos/p23-2.svg', 2),
(24, '/img/productos/p24-1.svg', 1),
(25, '/img/productos/p25-1.svg', 1),
(26, '/img/productos/p26-1.svg', 1),
(27, '/img/productos/p27-1.svg', 1),
(28, '/img/productos/p28-1.svg', 1),
(29, '/img/productos/p29-1.svg', 1),
(29, '/img/productos/p29-2.svg', 2),
(30, '/img/productos/p30-1.svg', 1),
(31, '/img/productos/p31-1.svg', 1),
(32, '/img/productos/p32-1.svg', 1),
(33, '/img/productos/p33-1.svg', 1),
(34, '/img/productos/p34-1.svg', 1),
(35, '/img/productos/p35-1.svg', 1),
(36, '/img/productos/p36-1.svg', 1),
(37, '/img/productos/p37-1.svg', 1),
(38, '/img/productos/p38-1.svg', 1),
(39, '/img/productos/p39-1.svg', 1),
(40, '/img/productos/p40-1.svg', 1),
(41, '/img/productos/p41-1.svg', 1),
(42, '/img/productos/p42-1.svg', 1),
(43, '/img/productos/p43-1.svg', 1),
(44, '/img/productos/p44-1.svg', 1);

-- Usuarios de prueba (clave: Guaria2026)
INSERT INTO usuario (id_usuario, nombre, correo, telefono, password, activo) VALUES
(1, 'Carlos Mora', 'admin@guaria.cr', '88887777', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true),
(2, 'Laura Méndez', 'vendedor@guaria.cr', '87776666', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true),
(3, 'Andrea Solís', 'cliente@guaria.cr', '86665555', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true),
(4, 'Mónica Rojas', 'monica@correo.com', '85554444', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', false);

-- Inserción de roles
insert into rol (id_rol, rol) values (1, 'ADMIN'), (2, 'VENDEDOR'), (3, 'USER');

-- Asignación de roles a usuarios
insert into usuario_rol (id_usuario, id_rol) values
(1,1), (1,2), (1,3), (2,2), (2,3), (3,3), (4,3);

-- Rutas que requieren un rol. El orden importa: la primera regla que coincide
-- es la que se aplica, por eso /admin/usuario/** va antes que /admin/**.
INSERT INTO ruta (ruta, id_rol) VALUES
('/admin/usuario/**', 1),
('/admin/**', 2),
('/carrito/**', 3),
('/favorito/**', 3),
('/pedido/**', 3),
('/resena/**', 3);

-- Rutas públicas, no requieren rol
INSERT INTO ruta (ruta, requiere_rol) VALUES
('/', false),
('/index', false),
('/catalogo/**', false),
('/producto/**', false),
('/artesano/**', false),
('/registro/**', false),
('/login', false),
('/acceso_denegado', false),
('/error', false),
('/errores/**', false),
('/fav/**', false),
('/favicon.ico', false),
('/css/**', false),
('/js/**', false),
('/img/**', false),
('/uploads/**', false),
('/webjars/**', false),
('/.well-known/**', false);

-- Constantes de la aplicación
INSERT INTO constante (atributo, valor) VALUES
('iva.porcentaje', '13'),
('envio.gratis.minimo', '40000'),
('catalogo.por.pagina', '12'),
('login.intentos.maximo', '5'),
('login.bloqueo.minutos', '15'),
('token.activacion.horas', '24'),
('token.recuperacion.minutos', '30'),
('producto.stock.bajo', '3'),
('producto.fotos.maximo', '5'),
('envio.costo.gam', '2500'),
('envio.costo.fuera', '3500'),
('regalo.costo', '1500'),
('regalo.mensaje.maximo', '200'),
('sinpe.numero', '8888-0000'),
('sinpe.horas.verificacion', '24'),
('resena.comentario.maximo', '500'),
('emisor.cedula', '3101000000');

-- Carrito guardado de la clienta de prueba
INSERT INTO carrito_item (id_usuario, id_producto, cantidad) VALUES
(3, 1, 2), (3, 17, 1), (3, 29, 1);

-- Favoritos de la clienta de prueba
INSERT INTO favorito (id_usuario, id_producto) VALUES
(3, 2), (3, 22), (3, 25), (3, 37);

-- Clientes de ejemplo con pedidos y reseñas (clave: Guaria2026)
INSERT INTO usuario (id_usuario, nombre, correo, telefono, password, activo) VALUES
(5, 'Mariana Quesada', 'mariana.quesada@ejemplo.test', '83334444', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true),
(6, 'Esteban Mora', 'esteban.mora@ejemplo.test', '84445555', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true),
(7, 'Lucía Fernández', 'lucia.fernandez@ejemplo.test', '85556666', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true),
(8, 'Pablo Jiménez', 'pablo.jimenez@ejemplo.test', '86667777', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true),
(9, 'Sofía Castro', 'sofia.castro@ejemplo.test', '87778888', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true),
(10, 'Diego Rojas', 'diego.rojas@ejemplo.test', '88889999', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true),
(11, 'Valeria Chaves', 'valeria.chaves@ejemplo.test', '89990000', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true),
(12, 'Gabriel Vega', 'gabriel.vega@ejemplo.test', '81112222', '$2a$10$EM73xNF.rSHUTz63aLrAm.M6hoD1zsJlQAAH2MkZrDx3PPfQP8kaS', true);

INSERT INTO usuario_rol (id_usuario, id_rol) VALUES
(5,3), (6,3), (7,3), (8,3), (9,3), (10,3), (11,3), (12,3);

-- Pedidos de ejemplo en todos los estados (HU-09 a HU-12, HU-15, HU-17)
INSERT INTO pedido (id_pedido, id_usuario, estado, metodo_entrega, destinatario, telefono, provincia, canton, distrito, otras_senas, en_gam, costo_envio, regalo, mensaje_regalo, costo_regalo, total_productos, total, iva, metodo_pago, tarjeta_marca, tarjeta_ultimos, sinpe_comprobante, sinpe_monto, apartado_hasta, numero_guia, fecha_pago, tipo_cedula, cedula, nombre_factura, clave_comprobante, consecutivo, fecha_creacion) VALUES
(10105, 3, 'ENTREGADO', 'ENVIO', 'Andrea Solís', '86665555', 'Heredia', 'Heredia', 'San Francisco', '200 m norte de la escuela, casa verde de dos pisos', true, 0.00, false, NULL, 0.00, 41500.00, 41500.00, 4774.34, 'TARJETA', 'Visa', '4821', NULL, NULL, NULL, 'RR103738858CR', DATE_SUB(NOW(), INTERVAL 230399 MINUTE), 'FISICA', '112340567', 'Andrea Solís', CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 230399 MINUTE), '%d%m%y'), '003101000000', '00100001010000010105', '1', LPAD(MOD(10105 * 7919 + 13, 100000000), 8, '0')), '00100001010000010105', DATE_SUB(NOW(), INTERVAL 230400 MINUTE)),
(10217, 3, 'ENTREGADO', 'RETIRO', 'Andrea Solís', '86665555', NULL, NULL, NULL, NULL, true, 0.00, false, NULL, 0.00, 12000.00, 12000.00, 1380.53, 'SINPE', NULL, NULL, '2026081902345678', 12000.00, NULL, NULL, DATE_SUB(NOW(), INTERVAL 143620 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 143620 MINUTE), '%d%m%y'), '003101000000', '00100001040000010217', '1', LPAD(MOD(10217 * 7919 + 13, 100000000), 8, '0')), '00100001040000010217', DATE_SUB(NOW(), INTERVAL 144000 MINUTE)),
(10233, 5, 'ENTREGADO', 'ENVIO', 'Mariana Quesada', '83334444', 'San José', 'Montes de Oca', 'San Pedro', 'Del Mall San Pedro 300 m sur', true, 2500.00, false, NULL, 0.00, 28000.00, 30500.00, 3508.85, 'TARJETA', 'Mastercard', '4444', NULL, NULL, NULL, 'RR103786218CR', DATE_SUB(NOW(), INTERVAL 129599 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 129599 MINUTE), '%d%m%y'), '003101000000', '00100001040000010233', '1', LPAD(MOD(10233 * 7919 + 13, 100000000), 8, '0')), '00100001040000010233', DATE_SUB(NOW(), INTERVAL 129600 MINUTE)),
(10260, 6, 'ENTREGADO', 'ENVIO', 'Esteban Mora', '84445555', 'Alajuela', 'San Carlos', 'Quesada', 'Barrio El Carmen, frente al parque', false, 0.00, false, NULL, 0.00, 45000.00, 45000.00, 5176.99, 'TARJETA', 'Visa', '4242', NULL, NULL, NULL, 'RR103796201CR', DATE_SUB(NOW(), INTERVAL 115199 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 115199 MINUTE), '%d%m%y'), '003101000000', '00100001040000010260', '1', LPAD(MOD(10260 * 7919 + 13, 100000000), 8, '0')), '00100001040000010260', DATE_SUB(NOW(), INTERVAL 115200 MINUTE)),
(10288, 7, 'ENTREGADO', 'ENVIO', 'Lucía Fernández', '85556666', 'Cartago', 'Cartago', 'Oriental', 'Detrás de la basílica, casa 12', true, 0.00, false, NULL, 0.00, 69000.00, 69000.00, 7938.05, 'SINPE', NULL, NULL, '2026090412349876', 69000.00, NULL, 'RR103806561CR', DATE_SUB(NOW(), INTERVAL 100420 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 100420 MINUTE), '%d%m%y'), '003101000000', '00100001040000010288', '1', LPAD(MOD(10288 * 7919 + 13, 100000000), 8, '0')), '00100001040000010288', DATE_SUB(NOW(), INTERVAL 100800 MINUTE)),
(10305, 8, 'ENTREGADO', 'ENVIO', 'Pablo Jiménez', '86667777', 'San José', 'Escazú', 'San Rafael', 'Condominio Los Laureles, casa 8', true, 2500.00, false, NULL, 0.00, 30700.00, 33200.00, 3819.47, 'TARJETA', 'Visa', '1881', NULL, NULL, NULL, 'RR103812859CR', DATE_SUB(NOW(), INTERVAL 86399 MINUTE), 'JURIDICA', '3101654321', 'Café La Esquina S. A.', CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 86399 MINUTE), '%d%m%y'), '003101000000', '00100001010000010305', '1', LPAD(MOD(10305 * 7919 + 13, 100000000), 8, '0')), '00100001010000010305', DATE_SUB(NOW(), INTERVAL 86400 MINUTE)),
(10322, 9, 'ENTREGADO', 'ENVIO', 'Sofía Castro', '87778888', 'Guanacaste', 'Liberia', 'Liberia', 'Barrio Los Ángeles, 100 m este de la iglesia', false, 0.00, false, NULL, 0.00, 40500.00, 40500.00, 4659.29, 'TARJETA', 'Mastercard', '5100', NULL, NULL, NULL, 'RR103819145CR', DATE_SUB(NOW(), INTERVAL 71999 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 71999 MINUTE), '%d%m%y'), '003101000000', '00100001040000010322', '1', LPAD(MOD(10322 * 7919 + 13, 100000000), 8, '0')), '00100001040000010322', DATE_SUB(NOW(), INTERVAL 72000 MINUTE)),
(10340, 10, 'ENTREGADO', 'ENVIO', 'Diego Rojas', '88889999', 'Heredia', 'Barva', 'San Pablo', 'Calle El Roble, portón negro', true, 0.00, false, NULL, 0.00, 47000.00, 47000.00, 5407.08, 'SINPE', NULL, NULL, '2026102512340011', 47000.00, NULL, 'RR103825804CR', DATE_SUB(NOW(), INTERVAL 57220 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 57220 MINUTE), '%d%m%y'), '003101000000', '00100001040000010340', '1', LPAD(MOD(10340 * 7919 + 13, 100000000), 8, '0')), '00100001040000010340', DATE_SUB(NOW(), INTERVAL 57600 MINUTE)),
(10356, 11, 'ENTREGADO', 'RETIRO', 'Valeria Chaves', '89990000', NULL, NULL, NULL, NULL, true, 0.00, false, NULL, 0.00, 50500.00, 50500.00, 5809.73, 'TARJETA', 'Visa', '0005', NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 43199 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 43199 MINUTE), '%d%m%y'), '003101000000', '00100001040000010356', '1', LPAD(MOD(10356 * 7919 + 13, 100000000), 8, '0')), '00100001040000010356', DATE_SUB(NOW(), INTERVAL 43200 MINUTE)),
(10368, 12, 'ENTREGADO', 'ENVIO', 'Gabriel Vega', '81112222', 'Puntarenas', 'Puntarenas', 'El Roble', 'Frente a la plaza de deportes', false, 0.00, false, NULL, 0.00, 40300.00, 40300.00, 4636.28, 'TARJETA', 'Visa', '7310', NULL, NULL, NULL, 'RR103836166CR', DATE_SUB(NOW(), INTERVAL 28799 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 28799 MINUTE), '%d%m%y'), '003101000000', '00100001040000010368', '1', LPAD(MOD(10368 * 7919 + 13, 100000000), 8, '0')), '00100001040000010368', DATE_SUB(NOW(), INTERVAL 28800 MINUTE)),
(10377, 5, 'ENTREGADO', 'ENVIO', 'Mariana Quesada', '83334444', 'San José', 'Montes de Oca', 'San Pedro', 'Del Mall San Pedro 300 m sur', true, 2500.00, false, NULL, 0.00, 13700.00, 16200.00, 1863.72, 'SINPE', NULL, NULL, '2026113012347788', 16200.00, NULL, 'RR103839499CR', DATE_SUB(NOW(), INTERVAL 21220 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 21220 MINUTE), '%d%m%y'), '003101000000', '00100001040000010377', '1', LPAD(MOD(10377 * 7919 + 13, 100000000), 8, '0')), '00100001040000010377', DATE_SUB(NOW(), INTERVAL 21600 MINUTE)),
(10391, 3, 'ENVIADO', 'ENVIO', 'Andrea Solís', '86665555', 'Heredia', 'Heredia', 'San Francisco', '200 m norte de la escuela, casa verde de dos pisos', true, 2500.00, false, NULL, 0.00, 18000.00, 20500.00, 2358.41, 'TARJETA', 'Visa', '4821', NULL, NULL, NULL, 'RR123456785CR', DATE_SUB(NOW(), INTERVAL 3119 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 3119 MINUTE), '%d%m%y'), '003101000000', '00100001040000010391', '1', LPAD(MOD(10391 * 7919 + 13, 100000000), 8, '0')), '00100001040000010391', DATE_SUB(NOW(), INTERVAL 3120 MINUTE)),
(10402, 12, 'CANCELADO', 'ENVIO', 'Gabriel Vega', '81112222', 'Puntarenas', 'Puntarenas', 'El Roble', 'Frente a la plaza de deportes', false, 3500.00, false, NULL, 0.00, 11500.00, 15000.00, 1725.66, 'SINPE', NULL, NULL, '2026120612340099', 15000.00, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 3060 MINUTE)),
(10449, 7, 'ENVIADO', 'ENVIO', 'Lucía Fernández', '85556666', 'Limón', 'Talamanca', 'Bratsi', 'Hone Creek, 50 m oeste del cruce', false, 3500.00, false, NULL, 0.00, 35500.00, 39000.00, 4486.73, 'SINPE', NULL, NULL, '2026120812341234', 39000.00, NULL, 'RR123456808CR', DATE_SUB(NOW(), INTERVAL 2500 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 2500 MINUTE), '%d%m%y'), '003101000000', '00100001040000010449', '1', LPAD(MOD(10449 * 7919 + 13, 100000000), 8, '0')), '00100001040000010449', DATE_SUB(NOW(), INTERVAL 2880 MINUTE)),
(10455, 12, 'ENVIADO', 'ENVIO', 'Gabriel Vega', '81112222', 'San José', 'Curridabat', 'Granadilla', 'Residencial Altamonte, casa 21', true, 0.00, false, NULL, 0.00, 42500.00, 42500.00, 4889.38, 'TARJETA', 'Mastercard', '9001', NULL, NULL, NULL, 'RR123456799CR', DATE_SUB(NOW(), INTERVAL 2759 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 2759 MINUTE), '%d%m%y'), '003101000000', '00100001040000010455', '1', LPAD(MOD(10455 * 7919 + 13, 100000000), 8, '0')), '00100001040000010455', DATE_SUB(NOW(), INTERVAL 2760 MINUTE)),
(10468, 11, 'EN_PREPARACION', 'RETIRO', 'Valeria Chaves', '89990000', NULL, NULL, NULL, NULL, true, 0.00, false, NULL, 0.00, 22000.00, 22000.00, 2530.97, 'SINPE', NULL, NULL, '2026121112345566', 22000.00, NULL, NULL, DATE_SUB(NOW(), INTERVAL 2020 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 2020 MINUTE), '%d%m%y'), '003101000000', '00100001040000010468', '1', LPAD(MOD(10468 * 7919 + 13, 100000000), 8, '0')), '00100001040000010468', DATE_SUB(NOW(), INTERVAL 2400 MINUTE)),
(10470, 10, 'EN_PREPARACION', 'ENVIO', 'Diego Rojas', '88889999', 'Alajuela', 'Alajuela', 'San José', 'Urbanización La Trinidad, casa 4B', true, 2500.00, false, NULL, 0.00, 26300.00, 28800.00, 3313.27, 'TARJETA', 'Visa', '6623', NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 2039 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 2039 MINUTE), '%d%m%y'), '003101000000', '00100001040000010470', '1', LPAD(MOD(10470 * 7919 + 13, 100000000), 8, '0')), '00100001040000010470', DATE_SUB(NOW(), INTERVAL 2040 MINUTE)),
(10474, 9, 'PAGADO', 'ENVIO', 'Sofía Castro', '87778888', 'Guanacaste', 'Liberia', 'Liberia', 'Barrio Los Ángeles, 100 m este de la iglesia', false, 3500.00, false, NULL, 0.00, 24400.00, 27900.00, 3209.73, 'SINPE', NULL, NULL, '2026121312340404', 27900.00, NULL, NULL, DATE_SUB(NOW(), INTERVAL 1420 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 1420 MINUTE), '%d%m%y'), '003101000000', '00100001040000010474', '1', LPAD(MOD(10474 * 7919 + 13, 100000000), 8, '0')), '00100001040000010474', DATE_SUB(NOW(), INTERVAL 1800 MINUTE)),
(10476, 7, 'PAGO_EN_REVISION', 'ENVIO', 'Lucía Fernández', '85556666', 'Cartago', 'Cartago', 'Oriental', 'Detrás de la basílica, casa 12', true, 2500.00, false, NULL, 0.00, 16800.00, 19300.00, 2220.35, 'SINPE', NULL, NULL, '2026121415403891', 19300.00, DATE_ADD(DATE_SUB(NOW(), INTERVAL 1270 MINUTE), INTERVAL 24 HOUR), NULL, NULL, NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 1290 MINUTE)),
(10479, 6, 'PAGO_EN_REVISION', 'ENVIO', 'Esteban Mora', '84445555', 'Alajuela', 'San Carlos', 'Quesada', 'Barrio El Carmen, frente al parque', false, 3500.00, false, NULL, 0.00, 37500.00, 41000.00, 4716.81, 'SINPE', NULL, NULL, '2026121418221307', 40000.00, DATE_ADD(DATE_SUB(NOW(), INTERVAL 1080 MINUTE), INTERVAL 24 HOUR), NULL, NULL, NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 1100 MINUTE)),
(10480, 8, 'PAGADO', 'ENVIO', 'Pablo Jiménez', '86667777', 'San José', 'Escazú', 'San Rafael', 'Condominio Los Laureles, casa 8', true, 2500.00, false, NULL, 0.00, 24000.00, 26500.00, 3048.67, 'TARJETA', 'Visa', '1881', NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 599 MINUTE), NULL, NULL, NULL, CONCAT('506', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 599 MINUTE), '%d%m%y'), '003101000000', '00100001040000010480', '1', LPAD(MOD(10480 * 7919 + 13, 100000000), 8, '0')), '00100001040000010480', DATE_SUB(NOW(), INTERVAL 600 MINUTE)),
(10481, 5, 'PAGO_EN_REVISION', 'ENVIO', 'Rosa Quesada', '83334444', 'Heredia', 'Barva', 'Santa Lucía', 'Casa de la abuela, portón blanco', true, 2500.00, true, '¡Feliz cumpleaños, abuela! Con todo el cariño de Mariana.', 1500.00, 34900.00, 38900.00, 4475.22, 'SINPE', NULL, NULL, '2026121509150022', 38900.00, DATE_ADD(DATE_SUB(NOW(), INTERVAL 355 MINUTE), INTERVAL 24 HOUR), NULL, NULL, NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 375 MINUTE)),
(10482, 8, 'RECIBIDO', 'ENVIO', 'Pablo Jiménez', '86667777', 'San José', 'Escazú', 'San Rafael', 'Condominio Los Laureles, casa 8', true, 2500.00, false, NULL, 0.00, 5600.00, 8100.00, 931.86, 'SINPE', NULL, NULL, NULL, NULL, DATE_ADD(DATE_SUB(NOW(), INTERVAL 120 MINUTE), INTERVAL 24 HOUR), NULL, NULL, NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 120 MINUTE));

INSERT INTO pedido_linea (id_pedido, id_producto, nombre, precio, cantidad) VALUES
(10105, 2, 'Vasija con motivo de jaguar', 28500.00, 1),
(10105, 17, 'Café de Tarrazú tostado medio, 340 g', 6500.00, 2),
(10217, 41, 'Jabón de cacao y miel', 3200.00, 2),
(10217, 38, 'Miel cremada con canela, 250 g', 5600.00, 1),
(10233, 1, 'Taza de cerámica chorotega', 12000.00, 1),
(10233, 9, 'Plato decorativo con greca', 16000.00, 1),
(10260, 1, 'Taza de cerámica chorotega', 12000.00, 2),
(10260, 17, 'Café de Tarrazú tostado medio, 340 g', 6500.00, 1),
(10260, 21, 'Chorreador de cenízaro con bolsita', 14500.00, 1),
(10288, 25, 'Máscara boruca tallada', 45000.00, 1),
(10288, 29, 'Bolso tejido en telar', 24000.00, 1),
(10305, 37, 'Miel de bosque de Monteverde, 500 g', 7800.00, 2),
(10305, 38, 'Miel cremada con canela, 250 g', 5600.00, 1),
(10305, 19, 'Café en grano proceso miel, 500 g', 9500.00, 1),
(10322, 1, 'Taza de cerámica chorotega', 12000.00, 1),
(10322, 2, 'Vasija con motivo de jaguar', 28500.00, 1),
(10340, 23, 'Carreta de Sarchí en miniatura', 15500.00, 1),
(10340, 24, 'Tabla de picar de cenízaro', 18500.00, 1),
(10340, 17, 'Café de Tarrazú tostado medio, 340 g', 6500.00, 2),
(10356, 32, 'Hamaca de algodón', 38000.00, 1),
(10356, 28, 'Caja pintada con motivos de carreta', 12500.00, 1),
(10368, 14, 'Taza con asa de rama', 11000.00, 2),
(10368, 16, 'Cuenco esmaltado verde', 13500.00, 1),
(10368, 20, 'Café molido para chorreador, 250 g', 4800.00, 1),
(10377, 18, 'Café de Tarrazú tostado oscuro, 340 g', 6500.00, 1),
(10377, 22, 'Café natural de Los Santos, 340 g', 7200.00, 1),
(10391, 40, 'Jabón de café y avena', 3200.00, 2),
(10391, 37, 'Miel de bosque de Monteverde, 500 g', 7800.00, 1),
(10391, 34, 'Chocolate 70 % de Talamanca, 100 g', 3800.00, 1),
(10402, 31, 'Cartera pequeña con diseño boruca', 11500.00, 1),
(10449, 30, 'Camino de mesa de algodón teñido', 19500.00, 1),
(10449, 33, 'Cojín tejido con tintes naturales', 16000.00, 1),
(10455, 5, 'Fuente para servir', 24500.00, 1),
(10455, 7, 'Juego de 4 posavasos de barro', 9500.00, 1),
(10455, 13, 'Portavelas de barro calado', 8500.00, 1),
(10468, 26, 'Rueda de carreta decorativa', 22000.00, 1),
(10470, 4, 'Plato hondo con greca', 16500.00, 1),
(10470, 11, 'Maceta con engobe rojo', 9800.00, 1),
(10474, 10, 'Juego de 2 tazas espresso', 14000.00, 1),
(10474, 36, 'Nibs de cacao tostado, 200 g', 5200.00, 2),
(10476, 35, 'Chocolate con café, 100 g', 4200.00, 2),
(10476, 42, 'Bálsamo de labios de cera de abeja', 2800.00, 3),
(10479, 6, 'Tinaja pequeña', 31000.00, 1),
(10479, 43, 'Aceite corporal de coco y vainilla', 6500.00, 1),
(10480, 3, 'Jarra de barro pulido', 19500.00, 1),
(10480, 44, 'Sales de baño con hierbas', 4500.00, 1),
(10481, 15, 'Juego de 4 platos de postre', 26000.00, 1),
(10481, 27, 'Juego de cucharas de guanacaste', 8900.00, 1),
(10482, 42, 'Bálsamo de labios de cera de abeja', 2800.00, 2);

INSERT INTO pedido_historial (id_pedido, estado, nota, fecha) VALUES
(10105, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 230400 MINUTE)),
(10105, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 230399 MINUTE)),
(10105, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 229319 MINUTE)),
(10105, 'ENVIADO', 'Guía de Correos de Costa Rica', DATE_SUB(NOW(), INTERVAL 228599 MINUTE)),
(10105, 'ENTREGADO', NULL, DATE_SUB(NOW(), INTERVAL 226439 MINUTE)),
(10217, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 144000 MINUTE)),
(10217, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026081902345678', DATE_SUB(NOW(), INTERVAL 143980 MINUTE)),
(10217, 'PAGADO', 'Pago verificado', DATE_SUB(NOW(), INTERVAL 143620 MINUTE)),
(10217, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 142540 MINUTE)),
(10217, 'ENTREGADO', 'Retirado en Sarchí', DATE_SUB(NOW(), INTERVAL 140740 MINUTE)),
(10233, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 129600 MINUTE)),
(10233, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 129599 MINUTE)),
(10233, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 128519 MINUTE)),
(10233, 'ENVIADO', 'Guía de Correos de Costa Rica', DATE_SUB(NOW(), INTERVAL 127799 MINUTE)),
(10233, 'ENTREGADO', NULL, DATE_SUB(NOW(), INTERVAL 125639 MINUTE)),
(10260, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 115200 MINUTE)),
(10260, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 115199 MINUTE)),
(10260, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 114119 MINUTE)),
(10260, 'ENVIADO', 'Guía de Correos de Costa Rica', DATE_SUB(NOW(), INTERVAL 113399 MINUTE)),
(10260, 'ENTREGADO', NULL, DATE_SUB(NOW(), INTERVAL 109799 MINUTE)),
(10288, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 100800 MINUTE)),
(10288, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026090412349876', DATE_SUB(NOW(), INTERVAL 100780 MINUTE)),
(10288, 'PAGADO', 'Pago verificado', DATE_SUB(NOW(), INTERVAL 100420 MINUTE)),
(10288, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 99340 MINUTE)),
(10288, 'ENVIADO', 'Guía de Correos de Costa Rica', DATE_SUB(NOW(), INTERVAL 98620 MINUTE)),
(10288, 'ENTREGADO', NULL, DATE_SUB(NOW(), INTERVAL 96460 MINUTE)),
(10305, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 86400 MINUTE)),
(10305, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 86399 MINUTE)),
(10305, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 85319 MINUTE)),
(10305, 'ENVIADO', 'Guía de Correos de Costa Rica', DATE_SUB(NOW(), INTERVAL 84599 MINUTE)),
(10305, 'ENTREGADO', NULL, DATE_SUB(NOW(), INTERVAL 82439 MINUTE)),
(10322, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 72000 MINUTE)),
(10322, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 71999 MINUTE)),
(10322, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 70919 MINUTE)),
(10322, 'ENVIADO', 'Guía de Correos de Costa Rica', DATE_SUB(NOW(), INTERVAL 70199 MINUTE)),
(10322, 'ENTREGADO', NULL, DATE_SUB(NOW(), INTERVAL 66599 MINUTE)),
(10340, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 57600 MINUTE)),
(10340, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026102512340011', DATE_SUB(NOW(), INTERVAL 57580 MINUTE)),
(10340, 'PAGADO', 'Pago verificado', DATE_SUB(NOW(), INTERVAL 57220 MINUTE)),
(10340, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 56140 MINUTE)),
(10340, 'ENVIADO', 'Guía de Correos de Costa Rica', DATE_SUB(NOW(), INTERVAL 55420 MINUTE)),
(10340, 'ENTREGADO', NULL, DATE_SUB(NOW(), INTERVAL 53260 MINUTE)),
(10356, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 43200 MINUTE)),
(10356, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 43199 MINUTE)),
(10356, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 42119 MINUTE)),
(10356, 'ENTREGADO', 'Retirado en Sarchí', DATE_SUB(NOW(), INTERVAL 40319 MINUTE)),
(10368, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 28800 MINUTE)),
(10368, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 28799 MINUTE)),
(10368, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 27719 MINUTE)),
(10368, 'ENVIADO', 'Guía de Correos de Costa Rica', DATE_SUB(NOW(), INTERVAL 26999 MINUTE)),
(10368, 'ENTREGADO', NULL, DATE_SUB(NOW(), INTERVAL 23399 MINUTE)),
(10377, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 21600 MINUTE)),
(10377, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026113012347788', DATE_SUB(NOW(), INTERVAL 21580 MINUTE)),
(10377, 'PAGADO', 'Pago verificado', DATE_SUB(NOW(), INTERVAL 21220 MINUTE)),
(10377, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 20140 MINUTE)),
(10377, 'ENVIADO', 'Guía de Correos de Costa Rica', DATE_SUB(NOW(), INTERVAL 19420 MINUTE)),
(10377, 'ENTREGADO', NULL, DATE_SUB(NOW(), INTERVAL 17260 MINUTE)),
(10391, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 3120 MINUTE)),
(10391, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 3119 MINUTE)),
(10391, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 2039 MINUTE)),
(10391, 'ENVIADO', 'Guía de Correos de Costa Rica RR123456785CR', DATE_SUB(NOW(), INTERVAL 1319 MINUTE)),
(10402, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 3060 MINUTE)),
(10402, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026120612340099', DATE_SUB(NOW(), INTERVAL 3040 MINUTE)),
(10402, 'CANCELADO', 'Pago SINPE no verificado en 24 horas', DATE_SUB(NOW(), INTERVAL 1600 MINUTE)),
(10449, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 2880 MINUTE)),
(10449, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026120812341234', DATE_SUB(NOW(), INTERVAL 2860 MINUTE)),
(10449, 'PAGADO', 'Pago verificado', DATE_SUB(NOW(), INTERVAL 2500 MINUTE)),
(10449, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 1420 MINUTE)),
(10449, 'ENVIADO', 'Guía de Correos de Costa Rica RR123456808CR', DATE_SUB(NOW(), INTERVAL 700 MINUTE)),
(10455, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 2760 MINUTE)),
(10455, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 2759 MINUTE)),
(10455, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 1679 MINUTE)),
(10455, 'ENVIADO', 'Guía de Correos de Costa Rica RR123456799CR', DATE_SUB(NOW(), INTERVAL 959 MINUTE)),
(10468, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 2400 MINUTE)),
(10468, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026121112345566', DATE_SUB(NOW(), INTERVAL 2380 MINUTE)),
(10468, 'PAGADO', 'Pago verificado', DATE_SUB(NOW(), INTERVAL 2020 MINUTE)),
(10468, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 940 MINUTE)),
(10470, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 2040 MINUTE)),
(10470, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 2039 MINUTE)),
(10470, 'EN_PREPARACION', NULL, DATE_SUB(NOW(), INTERVAL 959 MINUTE)),
(10474, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 1800 MINUTE)),
(10474, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026121312340404', DATE_SUB(NOW(), INTERVAL 1780 MINUTE)),
(10474, 'PAGADO', 'Pago verificado', DATE_SUB(NOW(), INTERVAL 1420 MINUTE)),
(10476, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 1290 MINUTE)),
(10476, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026121415403891', DATE_SUB(NOW(), INTERVAL 1270 MINUTE)),
(10479, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 1100 MINUTE)),
(10479, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026121418221307', DATE_SUB(NOW(), INTERVAL 1080 MINUTE)),
(10480, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 600 MINUTE)),
(10480, 'PAGADO', 'Pago aprobado por el banco', DATE_SUB(NOW(), INTERVAL 599 MINUTE)),
(10481, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 375 MINUTE)),
(10481, 'PAGO_EN_REVISION', 'Comprobante SINPE 2026121509150022', DATE_SUB(NOW(), INTERVAL 355 MINUTE)),
(10482, 'RECIBIDO', NULL, DATE_SUB(NOW(), INTERVAL 120 MINUTE));

-- Reseñas de clientes que recibieron sus pedidos (HU-14)
INSERT INTO resena (id_producto, id_usuario, id_pedido, estrellas, comentario, fecha_creacion) VALUES
(17, 3, 10105, 5, 'Llega fresquísimo y huele delicioso desde que se abre la bolsa. Ya es mi café de todos los días.', DATE_SUB(NOW(), INTERVAL 221760 MINUTE)),
(41, 3, 10217, 5, 'Deja la piel suave y el olor a cacao es muy rico. Lo retiré en Sarchí sin ningún problema.', DATE_SUB(NOW(), INTERVAL 135360 MINUTE)),
(1, 5, 10233, 5, 'Llegó muy bien empacada. El grabado se ve todavía más lindo en persona.', DATE_SUB(NOW(), INTERVAL 120960 MINUTE)),
(9, 5, 10233, 4, 'Muy bonito para la sala. Los colores son un poco más oscuros que en la foto.', DATE_SUB(NOW(), INTERVAL 120960 MINUTE)),
(1, 6, 10260, 5, 'Compré dos para regalar y encantaron. Se nota que están hechas a mano.', DATE_SUB(NOW(), INTERVAL 106560 MINUTE)),
(17, 6, 10260, 5, 'Excelente café, con notas a chocolate como dice la descripción.', DATE_SUB(NOW(), INTERVAL 106560 MINUTE)),
(21, 6, 10260, 4, 'Buen chorreador, la madera es muy bonita. Las bolsitas son un poco pequeñas.', DATE_SUB(NOW(), INTERVAL 106560 MINUTE)),
(25, 7, 10288, 5, 'Una pieza impresionante. Vino con una tarjeta que cuenta la historia del Juego de los Diablitos.', DATE_SUB(NOW(), INTERVAL 92160 MINUTE)),
(29, 7, 10288, 5, 'Los colores son preciosos y la tela es muy resistente.', DATE_SUB(NOW(), INTERVAL 92160 MINUTE)),
(37, 8, 10305, 5, 'La mejor miel que he probado. Se nota que no está calentada.', DATE_SUB(NOW(), INTERVAL 77760 MINUTE)),
(38, 8, 10305, 4, 'Muy rica con pan tostado. El frasco es pequeño para el precio.', DATE_SUB(NOW(), INTERVAL 77760 MINUTE)),
(19, 8, 10305, 5, 'Dulce y afrutado, perfecto para el chorreador.', DATE_SUB(NOW(), INTERVAL 77760 MINUTE)),
(1, 9, 10322, 4, 'Muy linda, aunque es un poco más pequeña de lo que esperaba. Revisen las medidas antes de comprar.', DATE_SUB(NOW(), INTERVAL 63360 MINUTE)),
(2, 9, 10322, 5, 'El jaguar está pintado con mucho detalle. Llegó perfecta hasta Liberia.', DATE_SUB(NOW(), INTERVAL 63360 MINUTE)),
(23, 10, 10340, 5, 'La pintura es increíble, parece una carreta de verdad en pequeño.', DATE_SUB(NOW(), INTERVAL 48960 MINUTE)),
(24, 10, 10340, 5, 'Madera muy pesada y bien terminada. Se ve que va a durar muchos años.', DATE_SUB(NOW(), INTERVAL 48960 MINUTE)),
(17, 10, 10340, 4, 'Muy buen café. Me gustaría que también lo vendieran molido.', DATE_SUB(NOW(), INTERVAL 48960 MINUTE)),
(32, 11, 10356, 5, 'Súper cómoda y bien tejida. La retiré en Sarchí y me explicaron cómo colgarla.', DATE_SUB(NOW(), INTERVAL 34560 MINUTE)),
(28, 11, 10356, 4, 'Bonita caja, ideal para guardar recuerdos.', DATE_SUB(NOW(), INTERVAL 34560 MINUTE)),
(14, 12, 10368, 5, 'Me encanta el detalle del asa. Aguanta perfecto el lavaplatos.', DATE_SUB(NOW(), INTERVAL 20160 MINUTE)),
(16, 12, 10368, 4, 'El verde es precioso. Es un poco más hondo de lo que pensaba.', DATE_SUB(NOW(), INTERVAL 20160 MINUTE)),
(20, 12, 10368, 5, 'Molido justo para el chorreador, como lo prometen.', DATE_SUB(NOW(), INTERVAL 20160 MINUTE)),
(18, 5, 10377, 4, 'Intenso y con mucho cuerpo. Bueno para espresso.', DATE_SUB(NOW(), INTERVAL 12960 MINUTE)),
(22, 5, 10377, 5, 'Las notas a mora son reales. Ojalá vuelva pronto a tener existencias.', DATE_SUB(NOW(), INTERVAL 12960 MINUTE));

-- La calificación y la cantidad de reseñas de cada producto salen de la tabla resena
UPDATE producto p LEFT JOIN (SELECT id_producto, ROUND(AVG(estrellas), 1) AS promedio, COUNT(*) AS cantidad
  FROM resena GROUP BY id_producto) r ON r.id_producto = p.id_producto
SET p.calificacion = COALESCE(r.promedio, 0), p.num_resenas = COALESCE(r.cantidad, 0);
