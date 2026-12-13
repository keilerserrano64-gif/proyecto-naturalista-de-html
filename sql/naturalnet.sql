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

START TRANSACTION;

INSERT INTO categoria (clave, nombre)
SELECT inicial.clave, inicial.nombre
FROM (
    SELECT 'vitaminas' AS clave, 'Vitaminas y Minerales' AS nombre
    UNION ALL SELECT 'tes', 'Tés Naturales'
    UNION ALL SELECT 'mieles', 'Mieles y Endulzantes'
) AS inicial
WHERE NOT EXISTS (SELECT 1 FROM categoria c WHERE c.clave = inicial.clave);

-- Carga el catálogo completo si todavía está vacío.
INSERT INTO producto (nombre, descripcion, imagen, categoria_id)
SELECT inicial.nombre, inicial.descripcion, inicial.imagen, c.id
FROM (
    SELECT 'vitaminas' AS clave, 'Vitamina A' AS nombre, '1.jpg' AS imagen, 'Esencial para mantener una visión saludable y fortalecer el sistema inmunológico.' AS descripcion
    UNION ALL SELECT 'vitaminas', 'Vitamina B1', '2.jpg', 'Ayuda a las células del organismo a transformar los carbohidratos en energía.'
    UNION ALL SELECT 'vitaminas', 'Vitamina B2', '3.jpg', 'Importante para el crecimiento corporal y la producción de glóbulos rojos.'
    UNION ALL SELECT 'vitaminas', 'Vitamina B6', '4.jpg', 'Clave para el desarrollo cerebral normal y para mantener saludable el sistema nervioso.'
    UNION ALL SELECT 'vitaminas', 'Vitamina B12', '5.jpg', 'Nutriente que ayuda a mantener sanas las neuronas y los glóbulos sanguíneos.'
    UNION ALL SELECT 'vitaminas', 'Vitamina C', '6.jpg', 'Poderoso antioxidante que repara tejidos y refuerza las defensas naturales.'
    UNION ALL SELECT 'vitaminas', 'Vitamina D', '7.jpg', 'Ayuda al cuerpo a absorber el calcio para mantener huesos fuertes y sanos.'
    UNION ALL SELECT 'vitaminas', 'Vitamina E', '8.jpg', 'Antioxidante que protege las células contra los daños de los radicales libres.'
    UNION ALL SELECT 'vitaminas', 'Vitamina K', '9.png', 'Elemento fundamental para la correcta coagulación de la sangre y salud ósea.'
    UNION ALL SELECT 'vitaminas', 'Multivitamínico', '10.png', 'Fórmula completa que aporta todas las vitaminas esenciales para el día a día.'
    UNION ALL SELECT 'vitaminas', 'Calcio', '11.png', 'Mineral indispensable para la rigidez y resistencia de la estructura ósea.'
    UNION ALL SELECT 'vitaminas', 'Magnesio', '12.png', 'Ayuda a regular la función de los músculos, el sistema nervioso y los niveles de energía.'
    UNION ALL SELECT 'vitaminas', 'Zinc', '13.png', 'Favorece el sistema inmunitario, la cicatrización de heridas y el metabolismo.'
    UNION ALL SELECT 'vitaminas', 'Hierro', '14.png', 'Mineral necesario para el crecimiento, desarrollo corporal y prevención de la anemia.'
    UNION ALL SELECT 'vitaminas', 'Omega 3', '15.png', 'Ácidos grasos esenciales que protegen el corazón y mejoran la función cerebral.'
    UNION ALL SELECT 'vitaminas', 'Colágeno', '16.png', 'Proteína que aporta elasticidad a la piel y fortalece articulaciones, uñas y cabello.'
    UNION ALL SELECT 'vitaminas', 'Biotina', '17.png', 'Vitamina B7, excelente estimulante para el crecimiento saludable del cabello y las uñas.'
    UNION ALL SELECT 'vitaminas', 'Ácido Fólico', '18.png', 'Vital para la producción de células nuevas; altamente recomendado en etapas de gestación.'
    UNION ALL SELECT 'vitaminas', 'Selenio', '19.png', 'Mineral con propiedades antioxidantes que protege el correcto funcionamiento tiroideo.'
    UNION ALL SELECT 'vitaminas', 'Potasio', '20.png', 'Ayuda a la contracción muscular, la función nerviosa y a mantener un ritmo cardíaco constante.'
    UNION ALL SELECT 'tes', 'Té de Manzanilla', '21.png', 'Infusión relajante ideal para calmar los dolores estomacales y conciliar el sueño.'
    UNION ALL SELECT 'tes', 'Té Verde', '22.png', 'Bebida rica en antioxidantes que acelera el metabolismo y aporta energía limpia.'
    UNION ALL SELECT 'tes', 'Té Negro', '23.png', 'Infusión estimulante con un sabor intenso, perfecta para mejorar el estado de alerta.'
    UNION ALL SELECT 'tes', 'Té de Canela', '24.png', 'Deliciosa infusión aromática que ayuda a regular los niveles de azúcar en la sangre.'
    UNION ALL SELECT 'tes', 'Té de Jengibre', '25.png', 'Bebida con propiedades antiinflamatorias y excelente aliada contra las náuseas.'
    UNION ALL SELECT 'tes', 'Té de Menta', '26.png', 'Infusión refrescante que favorece una digestión ligera después de comidas pesadas.'
    UNION ALL SELECT 'tes', 'Té de Hierbabuena', '27.png', 'Alivia los gases digestivos y brinda una sensación refrescante al instante.'
    UNION ALL SELECT 'tes', 'Té de Limón', '28.png', 'Bebida cítrica depurativa, excelente para desintoxicar el cuerpo por las mañanas.'
    UNION ALL SELECT 'tes', 'Té de Romero', '29.png', 'Infusión herbal que mejora la memoria, la circulación y la digestión.'
    UNION ALL SELECT 'tes', 'Té de Toronjil', '30.png', 'Conocido también como melisa, es ideal para aliviar el estrés y la ansiedad.'
    UNION ALL SELECT 'tes', 'Té de Eucalipto', '31.png', 'Aliado tradicional para despejar las vías respiratorias durante resfriados.'
    UNION ALL SELECT 'tes', 'Té de Valeriana', '32.png', 'Infusión con potentes propiedades sedantes naturales para combatir el insomnio crónico.'
    UNION ALL SELECT 'tes', 'Té de Lavanda', '33.png', 'Bebida con un aroma calmante que reduce la tensión nerviosa y relaja el cuerpo.'
    UNION ALL SELECT 'tes', 'Té de Anís', '34.png', 'Infusión dulce que alivia cólicos estomacales y reduce la hinchazón abdominal.'
    UNION ALL SELECT 'tes', 'Té de Cola de Caballo', '35.png', 'Excelente diurético natural que ayuda a eliminar la retención de líquidos.'
    UNION ALL SELECT 'tes', 'Té de Hibisco', '36.jpeg', 'Té de flor de Jamaica, rico en vitamina C y excelente para controlar la presión arterial.'
    UNION ALL SELECT 'tes', 'Té de Ortiga', '37.png', 'Infusión purificante que ayuda a desintoxicar los riñones y aporta hierro.'
    UNION ALL SELECT 'tes', 'Té de Diente de León', '38.png', 'Tónico amargo natural que favorece la salud del hígado y estimula la digestión.'
    UNION ALL SELECT 'tes', 'Té de Sauco', '39.png', 'Infusión tradicional empleada para disminuir la fiebre y tratar síntomas gripales.'
    UNION ALL SELECT 'tes', 'Té de Frutos Rojos', '40.png', 'Una mezcla frutal y deliciosa, cargada de antioxidantes y de sabor vibrante.'
    UNION ALL SELECT 'mieles', 'Miel de Abeja', '41.png', 'Miel 100% natural, ideal para endulzar de forma saludable y calmar la garganta.'
    UNION ALL SELECT 'mieles', 'Miel de Flores', '42.png', 'Recolectada de diversos campos florales, ofrece un sabor suave, dulce y aromático.'
    UNION ALL SELECT 'mieles', 'Miel de Eucalipto', '43.png', 'Miel de color oscuro y matices balsámicos, ideal para las vías respiratorias.'
    UNION ALL SELECT 'mieles', 'Miel de Romero', '44.png', 'Textura cristalina y propiedades digestivas y estimulantes para la mente.'
    UNION ALL SELECT 'mieles', 'Miel de Azahar', '45.png', 'Proveniente de las flores del naranjo, posee un exquisito aroma y efectos relajantes.'
    UNION ALL SELECT 'mieles', 'Panela en Polvo', '46.png', 'Jugo de caña deshidratado puro y fácil de disolver en cualquier bebida.'
    UNION ALL SELECT 'mieles', 'Panela Granulada', '47.png', 'Endulzante tradicional sin refinar que conserva sus minerales naturales esenciales.'
    UNION ALL SELECT 'mieles', 'Stevia Natural', '48.png', 'Hojas trituradas de stevia pura, con cero calorías y libre de químicos.'
    UNION ALL SELECT 'mieles', 'Stevia Líquida', '49.png', 'Extracto concentrado de stevia en gotas, práctico para endulzar postres y cafés.'
    UNION ALL SELECT 'mieles', 'Miel de Caña', '50.png', 'Sirope denso extraído de la caña de azúcar, rico en hierro y potasio.'
    UNION ALL SELECT 'mieles', 'Jarabe de Agave', '51.png', 'Endulzante orgánico de bajo índice glucémico extraído del agave mexicano.'
    UNION ALL SELECT 'mieles', 'Jarabe de Arce', '52.png', 'Sirope puro de arce canadiense, perfecto para tus desayunos y hot cakes.'
    UNION ALL SELECT 'mieles', 'Azúcar de Coco', '53.jpeg', 'Extraído de la flor de la palma de coco, aporta un suave y delicioso toque a caramelo.'
    UNION ALL SELECT 'mieles', 'Melaza', '54.jpeg', 'Subproducto de la caña con alta concentración de nutrientes y sabor robusto.'
    UNION ALL SELECT 'mieles', 'Miel Orgánica', '55.jpeg', 'Producida en entornos libres de pesticidas, respetando el ciclo natural de las abejas.'
    UNION ALL SELECT 'mieles', 'Miel Multifloral', '56.png', 'Combina notas de diferentes especies florales logrando un perfil único.'
    UNION ALL SELECT 'mieles', 'Miel Pura', '57.png', 'Miel cruda sin procesos de filtrado ni calentamientos extremos, intacta de fábrica.'
    UNION ALL SELECT 'mieles', 'Miel Artesanal', '58.png', 'Cosechada a pequeña escala por apicultores locales con técnicas tradicionales.'
    UNION ALL SELECT 'mieles', 'Miel con Propóleo', '59.png', 'Poderoso antibiótico natural que reconforta la garganta irritada y sube defensas.'
    UNION ALL SELECT 'mieles', 'Miel con Jengibre', '60.png', 'Fusión picante y dulce, excelente para activar la digestión y el calor corporal.'
) AS inicial
JOIN categoria c ON c.clave = inicial.clave
WHERE NOT EXISTS (SELECT 1 FROM producto);

COMMIT;

-- Ejemplos opcionales para probar los formularios y la administración.
-- INSERT INTO mensaje_contacto (nombre, correo, mensaje, fecha)
-- VALUES ('Ana Ejemplo', 'ana@example.com', 'Quisiera saber el horario de atención.', NOW());
-- INSERT INTO opinion (nombre, estrellas, comentario, fecha)
-- VALUES ('Ana Ejemplo', 5, 'Encontré el producto que buscaba.', CURRENT_DATE);
