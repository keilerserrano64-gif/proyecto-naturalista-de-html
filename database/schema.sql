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
    PRIMARY KEY (id),
    CONSTRAINT fk_producto_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id)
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
    PRIMARY KEY (id),
    CONSTRAINT uq_cliente_correo UNIQUE (correo)
) ENGINE=InnoDB;

-- Sesiones abiertas ("seguir conectado"): la usa Spring Security y la llena solo.
CREATE TABLE IF NOT EXISTS persistent_logins (
    username VARCHAR(120) NOT NULL,
    series VARCHAR(64) NOT NULL,
    token VARCHAR(64) NOT NULL,
    last_used TIMESTAMP NOT NULL,
    PRIMARY KEY (series)
) ENGINE=InnoDB;
