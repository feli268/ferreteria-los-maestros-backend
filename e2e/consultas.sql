-- Consultas que se ejecutan sobre la base MySQL real después del recorrido (salida en evidencias/mysql.txt).
SELECT 'TABLAS DE LA BASE ferreteria' AS titulo;
SHOW TABLES;

SELECT 'ESTRUCTURA: usuario' AS titulo;
DESCRIBE usuario;
SELECT 'ESTRUCTURA: categoria' AS titulo;
DESCRIBE categoria;
SELECT 'ESTRUCTURA: producto' AS titulo;
DESCRIBE producto;
SELECT 'ESTRUCTURA: boleta' AS titulo;
DESCRIBE boleta;
SELECT 'ESTRUCTURA: detalle_boleta' AS titulo;
DESCRIBE detalle_boleta;

SELECT 'RELACIONES (claves foráneas)' AS titulo;
SELECT TABLE_NAME AS tabla, COLUMN_NAME AS columna, REFERENCED_TABLE_NAME AS referencia, REFERENCED_COLUMN_NAME AS columna_referenciada
FROM information_schema.KEY_COLUMN_USAGE
WHERE TABLE_SCHEMA = 'ferreteria' AND REFERENCED_TABLE_NAME IS NOT NULL
ORDER BY TABLE_NAME, COLUMN_NAME;

SELECT 'CANTIDAD DE REGISTROS POR TABLA' AS titulo;
SELECT 'categoria' AS tabla, COUNT(*) AS registros FROM categoria
UNION ALL SELECT 'producto', COUNT(*) FROM producto
UNION ALL SELECT 'usuario', COUNT(*) FROM usuario
UNION ALL SELECT 'boleta', COUNT(*) FROM boleta
UNION ALL SELECT 'detalle_boleta', COUNT(*) FROM detalle_boleta;

SELECT 'USUARIOS: las contraseñas se guardan cifradas (BCrypt)' AS titulo;
SELECT run, email, rol, LEFT(password, 7) AS inicio_del_hash, LENGTH(password) AS largo_hash FROM usuario ORDER BY rol, run;

SELECT 'BOLETAS Y SU DETALLE (JOIN boleta - detalle_boleta - producto - categoria)' AS titulo;
SELECT b.numero, b.estado, b.monto_total, d.nombre_producto, d.cantidad, c.nombre AS categoria
FROM boleta b
JOIN detalle_boleta d ON d.boleta_id = b.id
JOIN producto p ON p.id = d.producto_id
JOIN categoria c ON c.id = p.categoria_id
ORDER BY b.numero, d.id;
