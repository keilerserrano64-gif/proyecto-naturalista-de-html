CREATE DATABASE IF NOT EXISTS naturalnet
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE naturalnet;

CREATE TABLE IF NOT EXISTS categoria (
    id BIGINT NOT NULL AUTO_INCREMENT,
    clave VARCHAR(40) NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_categoria_clave UNIQUE (clave)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS producto (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    imagen VARCHAR(100) NOT NULL,
    categoria_id BIGINT NOT NULL,
    precio INT NOT NULL,              -- en pesos, sin decimales: 25000 = $ 25.000
    existencias INT NOT NULL,         -- unidades en bodega; 0 = agotado
    PRIMARY KEY (id),
    CONSTRAINT fk_producto_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id),
    CONSTRAINT chk_producto_precio CHECK (precio >= 0),
    CONSTRAINT chk_producto_existencias CHECK (existencias >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS mensaje_contacto (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL,
    correo VARCHAR(120) NOT NULL,
    mensaje VARCHAR(500) NOT NULL,
    fecha DATETIME NOT NULL,
    leido BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS opinion (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(60) NOT NULL,
    estrellas INT NOT NULL,
    comentario VARCHAR(300) NOT NULL,
    fecha DATE NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_opinion_estrellas CHECK (estrellas BETWEEN 1 AND 5)
) ENGINE=InnoDB;

-- Administradores. No se crean desde la página: se insertan aquí, por ejemplo
--   INSERT INTO personal (nombre, correo, clave) VALUES ('Ana', 'ana@correo.com', 'MiClave123');
-- La clave se inserta tal cual y la aplicación la cifra con BCrypt al arrancar
-- (o cuando esa persona entra), así en la tabla no queda la clave a la vista.
CREATE TABLE IF NOT EXISTS personal (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL,
    correo VARCHAR(120) NOT NULL,
    clave VARCHAR(100) NOT NULL,
    fecha_alta DATE NOT NULL DEFAULT (CURRENT_DATE),
    foto MEDIUMTEXT NULL,            -- foto de perfil (data URL); NULL = silueta gris
    PRIMARY KEY (id),
    CONSTRAINT uq_personal_correo UNIQUE (correo)
) ENGINE=InnoDB;

-- Clientes: cada uno crea su cuenta en /registro. Clave cifrada con BCrypt.
CREATE TABLE IF NOT EXISTS cliente (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL,
    correo VARCHAR(120) NOT NULL,
    clave VARCHAR(100) NOT NULL,
    fecha_registro DATE NOT NULL,
    foto MEDIUMTEXT NULL,            -- foto de perfil (data URL); NULL = silueta gris
    PRIMARY KEY (id),
    CONSTRAINT uq_cliente_correo UNIQUE (correo)
) ENGINE=InnoDB;

-- Ventas: un pedido por compra. El carrito no va aquí: vive en el navegador (localStorage) hasta pagar.
CREATE TABLE IF NOT EXISTS venta (
    id BIGINT NOT NULL AUTO_INCREMENT,
    cliente_id BIGINT NOT NULL,
    fecha DATETIME NOT NULL,
    estado VARCHAR(20) NOT NULL,      -- PENDIENTE, ENVIADA, ENTREGADA o CANCELADA
    metodo_pago VARCHAR(20) NOT NULL, -- CONTRA_ENTREGA o TRANSFERENCIA
    direccion VARCHAR(150) NOT NULL,
    telefono VARCHAR(20) NOT NULL,
    total INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_venta_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id)
) ENGINE=InnoDB;

-- Productos de cada venta. Nombre, imagen y precio se copian al comprar:
-- si luego el producto cambia de precio o se borra, el pedido no cambia (producto_id queda NULL).
CREATE TABLE IF NOT EXISTS detalle_venta (
    id BIGINT NOT NULL AUTO_INCREMENT,
    venta_id BIGINT NOT NULL,
    producto_id BIGINT NULL,
    nombre VARCHAR(100) NOT NULL,
    imagen VARCHAR(100) NOT NULL,
    precio_unitario INT NOT NULL,
    cantidad INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_detalle_venta FOREIGN KEY (venta_id) REFERENCES venta (id),
    CONSTRAINT fk_detalle_producto FOREIGN KEY (producto_id) REFERENCES producto (id) ON DELETE SET NULL,
    CONSTRAINT chk_detalle_cantidad CHECK (cantidad > 0)
) ENGINE=InnoDB;
