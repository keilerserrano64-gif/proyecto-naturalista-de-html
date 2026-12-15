-- Datos iniciales de Naturalnet: 3 categorías y 60 productos con precio y existencias.
-- Ejecutar después de schema.sql. Si ya hay datos, no los duplica.
USE naturalnet;

START TRANSACTION;

INSERT INTO categoria (clave, nombre)
SELECT inicial.clave, inicial.nombre
FROM (
    SELECT 'vitaminas' AS clave, 'Vitaminas y Minerales' AS nombre
    UNION ALL SELECT 'tes', 'Tés Naturales'
    UNION ALL SELECT 'mieles', 'Mieles y Endulzantes'
) AS inicial
WHERE NOT EXISTS (SELECT 1 FROM categoria c WHERE c.clave = inicial.clave);

-- Carga el catálogo completo si todavía está vacío. Cada producto empieza con 25 unidades.
INSERT INTO producto (nombre, descripcion, imagen, categoria_id, precio, existencias)
SELECT inicial.nombre, inicial.descripcion, inicial.imagen, c.id, inicial.precio, 25
FROM (
    SELECT 'vitaminas' AS clave, 'Vitamina A' AS nombre, '1.jpg' AS imagen, 28000 AS precio, 'Esencial para mantener una visión saludable y fortalecer el sistema inmunológico.' AS descripcion
    UNION ALL SELECT 'vitaminas', 'Vitamina B1', '2.jpg', 24000, 'Ayuda a las células del organismo a transformar los carbohidratos en energía.'
    UNION ALL SELECT 'vitaminas', 'Vitamina B2', '3.jpg', 24000, 'Importante para el crecimiento corporal y la producción de glóbulos rojos.'
    UNION ALL SELECT 'vitaminas', 'Vitamina B6', '4.jpg', 26000, 'Clave para el desarrollo cerebral normal y para mantener saludable el sistema nervioso.'
    UNION ALL SELECT 'vitaminas', 'Vitamina B12', '5.jpg', 32000, 'Nutriente que ayuda a mantener sanas las neuronas y los glóbulos sanguíneos.'
    UNION ALL SELECT 'vitaminas', 'Vitamina C', '6.jpg', 22000, 'Poderoso antioxidante que repara tejidos y refuerza las defensas naturales.'
    UNION ALL SELECT 'vitaminas', 'Vitamina D', '7.jpg', 35000, 'Ayuda al cuerpo a absorber el calcio para mantener huesos fuertes y sanos.'
    UNION ALL SELECT 'vitaminas', 'Vitamina E', '8.jpg', 30000, 'Antioxidante que protege las células contra los daños de los radicales libres.'
    UNION ALL SELECT 'vitaminas', 'Vitamina K', '9.png', 34000, 'Elemento fundamental para la correcta coagulación de la sangre y salud ósea.'
    UNION ALL SELECT 'vitaminas', 'Multivitamínico', '10.png', 48000, 'Fórmula completa que aporta todas las vitaminas esenciales para el día a día.'
    UNION ALL SELECT 'vitaminas', 'Calcio', '11.png', 27000, 'Mineral indispensable para la rigidez y resistencia de la estructura ósea.'
    UNION ALL SELECT 'vitaminas', 'Magnesio', '12.png', 29000, 'Ayuda a regular la función de los músculos, el sistema nervioso y los niveles de energía.'
    UNION ALL SELECT 'vitaminas', 'Zinc', '13.png', 23000, 'Favorece el sistema inmunitario, la cicatrización de heridas y el metabolismo.'
    UNION ALL SELECT 'vitaminas', 'Hierro', '14.png', 25000, 'Mineral necesario para el crecimiento, desarrollo corporal y prevención de la anemia.'
    UNION ALL SELECT 'vitaminas', 'Omega 3', '15.png', 52000, 'Ácidos grasos esenciales que protegen el corazón y mejoran la función cerebral.'
    UNION ALL SELECT 'vitaminas', 'Colágeno', '16.png', 65000, 'Proteína que aporta elasticidad a la piel y fortalece articulaciones, uñas y cabello.'
    UNION ALL SELECT 'vitaminas', 'Biotina', '17.png', 38000, 'Vitamina B7, excelente estimulante para el crecimiento saludable del cabello y las uñas.'
    UNION ALL SELECT 'vitaminas', 'Ácido Fólico', '18.png', 21000, 'Vital para la producción de células nuevas; altamente recomendado en etapas de gestación.'
    UNION ALL SELECT 'vitaminas', 'Selenio', '19.png', 31000, 'Mineral con propiedades antioxidantes que protege el correcto funcionamiento tiroideo.'
    UNION ALL SELECT 'vitaminas', 'Potasio', '20.png', 26000, 'Ayuda a la contracción muscular, la función nerviosa y a mantener un ritmo cardíaco constante.'
    UNION ALL SELECT 'tes', 'Té de Manzanilla', '21.png', 9000, 'Infusión relajante ideal para calmar los dolores estomacales y conciliar el sueño.'
    UNION ALL SELECT 'tes', 'Té Verde', '22.png', 12000, 'Bebida rica en antioxidantes que acelera el metabolismo y aporta energía limpia.'
    UNION ALL SELECT 'tes', 'Té Negro', '23.png', 11000, 'Infusión estimulante con un sabor intenso, perfecta para mejorar el estado de alerta.'
    UNION ALL SELECT 'tes', 'Té de Canela', '24.png', 10000, 'Deliciosa infusión aromática que ayuda a regular los niveles de azúcar en la sangre.'
    UNION ALL SELECT 'tes', 'Té de Jengibre', '25.png', 11500, 'Bebida con propiedades antiinflamatorias y excelente aliada contra las náuseas.'
    UNION ALL SELECT 'tes', 'Té de Menta', '26.png', 9000, 'Infusión refrescante que favorece una digestión ligera después de comidas pesadas.'
    UNION ALL SELECT 'tes', 'Té de Hierbabuena', '27.png', 9000, 'Alivia los gases digestivos y brinda una sensación refrescante al instante.'
    UNION ALL SELECT 'tes', 'Té de Limón', '28.png', 9500, 'Bebida cítrica depurativa, excelente para desintoxicar el cuerpo por las mañanas.'
    UNION ALL SELECT 'tes', 'Té de Romero', '29.png', 10000, 'Infusión herbal que mejora la memoria, la circulación y la digestión.'
    UNION ALL SELECT 'tes', 'Té de Toronjil', '30.png', 10500, 'Conocido también como melisa, es ideal para aliviar el estrés y la ansiedad.'
    UNION ALL SELECT 'tes', 'Té de Eucalipto', '31.png', 10000, 'Aliado tradicional para despejar las vías respiratorias durante resfriados.'
    UNION ALL SELECT 'tes', 'Té de Valeriana', '32.png', 14000, 'Infusión con potentes propiedades sedantes naturales para combatir el insomnio crónico.'
    UNION ALL SELECT 'tes', 'Té de Lavanda', '33.png', 13000, 'Bebida con un aroma calmante que reduce la tensión nerviosa y relaja el cuerpo.'
    UNION ALL SELECT 'tes', 'Té de Anís', '34.png', 9000, 'Infusión dulce que alivia cólicos estomacales y reduce la hinchazón abdominal.'
    UNION ALL SELECT 'tes', 'Té de Cola de Caballo', '35.png', 12500, 'Excelente diurético natural que ayuda a eliminar la retención de líquidos.'
    UNION ALL SELECT 'tes', 'Té de Hibisco', '36.jpeg', 12000, 'Té de flor de Jamaica, rico en vitamina C y excelente para controlar la presión arterial.'
    UNION ALL SELECT 'tes', 'Té de Ortiga', '37.png', 11000, 'Infusión purificante que ayuda a desintoxicar los riñones y aporta hierro.'
    UNION ALL SELECT 'tes', 'Té de Diente de León', '38.png', 13500, 'Tónico amargo natural que favorece la salud del hígado y estimula la digestión.'
    UNION ALL SELECT 'tes', 'Té de Sauco', '39.png', 11000, 'Infusión tradicional empleada para disminuir la fiebre y tratar síntomas gripales.'
    UNION ALL SELECT 'tes', 'Té de Frutos Rojos', '40.png', 14500, 'Una mezcla frutal y deliciosa, cargada de antioxidantes y de sabor vibrante.'
    UNION ALL SELECT 'mieles', 'Miel de Abeja', '41.png', 22000, 'Miel 100% natural, ideal para endulzar de forma saludable y calmar la garganta.'
    UNION ALL SELECT 'mieles', 'Miel de Flores', '42.png', 24000, 'Recolectada de diversos campos florales, ofrece un sabor suave, dulce y aromático.'
    UNION ALL SELECT 'mieles', 'Miel de Eucalipto', '43.png', 26000, 'Miel de color oscuro y matices balsámicos, ideal para las vías respiratorias.'
    UNION ALL SELECT 'mieles', 'Miel de Romero', '44.png', 27000, 'Textura cristalina y propiedades digestivas y estimulantes para la mente.'
    UNION ALL SELECT 'mieles', 'Miel de Azahar', '45.png', 29000, 'Proveniente de las flores del naranjo, posee un exquisito aroma y efectos relajantes.'
    UNION ALL SELECT 'mieles', 'Panela en Polvo', '46.png', 8500, 'Jugo de caña deshidratado puro y fácil de disolver en cualquier bebida.'
    UNION ALL SELECT 'mieles', 'Panela Granulada', '47.png', 7500, 'Endulzante tradicional sin refinar que conserva sus minerales naturales esenciales.'
    UNION ALL SELECT 'mieles', 'Stevia Natural', '48.png', 16000, 'Hojas trituradas de stevia pura, con cero calorías y libre de químicos.'
    UNION ALL SELECT 'mieles', 'Stevia Líquida', '49.png', 19000, 'Extracto concentrado de stevia en gotas, práctico para endulzar postres y cafés.'
    UNION ALL SELECT 'mieles', 'Miel de Caña', '50.png', 9500, 'Sirope denso extraído de la caña de azúcar, rico en hierro y potasio.'
    UNION ALL SELECT 'mieles', 'Jarabe de Agave', '51.png', 28000, 'Endulzante orgánico de bajo índice glucémico extraído del agave mexicano.'
    UNION ALL SELECT 'mieles', 'Jarabe de Arce', '52.png', 45000, 'Sirope puro de arce canadiense, perfecto para tus desayunos y hot cakes.'
    UNION ALL SELECT 'mieles', 'Azúcar de Coco', '53.jpeg', 21000, 'Extraído de la flor de la palma de coco, aporta un suave y delicioso toque a caramelo.'
    UNION ALL SELECT 'mieles', 'Melaza', '54.jpeg', 12000, 'Subproducto de la caña con alta concentración de nutrientes y sabor robusto.'
    UNION ALL SELECT 'mieles', 'Miel Orgánica', '55.jpeg', 34000, 'Producida en entornos libres de pesticidas, respetando el ciclo natural de las abejas.'
    UNION ALL SELECT 'mieles', 'Miel Multifloral', '56.png', 25000, 'Combina notas de diferentes especies florales logrando un perfil único.'
    UNION ALL SELECT 'mieles', 'Miel Pura', '57.png', 30000, 'Miel cruda sin procesos de filtrado ni calentamientos extremos, intacta de fábrica.'
    UNION ALL SELECT 'mieles', 'Miel Artesanal', '58.png', 32000, 'Cosechada a pequeña escala por apicultores locales con técnicas tradicionales.'
    UNION ALL SELECT 'mieles', 'Miel con Propóleo', '59.png', 36000, 'Poderoso antibiótico natural que reconforta la garganta irritada y sube defensas.'
    UNION ALL SELECT 'mieles', 'Miel con Jengibre', '60.png', 27000, 'Fusión picante y dulce, excelente para activar la digestión y el calor corporal.'
) AS inicial
JOIN categoria c ON c.clave = inicial.clave
WHERE NOT EXISTS (SELECT 1 FROM producto);

COMMIT;

-- Ejemplos opcionales para probar los formularios y la administración.
-- INSERT INTO mensaje_contacto (nombre, correo, mensaje, fecha)
-- VALUES ('Ana Ejemplo', 'ana@example.com', 'Quisiera saber el horario de atención.', NOW());
-- INSERT INTO opinion (nombre, estrellas, comentario, fecha)
-- VALUES ('Ana Ejemplo', 5, 'Encontré el producto que buscaba.', CURRENT_DATE);
