-- 01_crear_bases_mysql.sql: crea las 4 bases de datos (una por microservicio con datos) y una cuenta MySQL por servicio,
-- cada una con acceso SOLO a su base. Es opcional: por defecto los servicios usan H2 (archivos locales) y no necesitan MySQL.
-- Ejecutar con una cuenta administradora en MySQL Workbench. CAMBIA las contraseñas y cópialas a las variables DB_PASSWORD.
-- Nota: el Gateway no tiene base de datos.
CREATE DATABASE IF NOT EXISTS gasexpress_seguridad CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS gasexpress_usuarios  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS gasexpress_productos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS gasexpress_ventas    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'gx_seguridad'@'localhost' IDENTIFIED BY 'CambiarSeguridad123!';
CREATE USER IF NOT EXISTS 'gx_usuarios'@'localhost'  IDENTIFIED BY 'CambiarUsuarios123!';
CREATE USER IF NOT EXISTS 'gx_productos'@'localhost' IDENTIFIED BY 'CambiarProductos123!';
CREATE USER IF NOT EXISTS 'gx_ventas'@'localhost'    IDENTIFIED BY 'CambiarVentas123!';

GRANT ALL PRIVILEGES ON gasexpress_seguridad.* TO 'gx_seguridad'@'localhost';
GRANT ALL PRIVILEGES ON gasexpress_usuarios.*  TO 'gx_usuarios'@'localhost';
GRANT ALL PRIVILEGES ON gasexpress_productos.* TO 'gx_productos'@'localhost';
GRANT ALL PRIVILEGES ON gasexpress_ventas.*    TO 'gx_ventas'@'localhost';
-- IF NOT EXISTS no cambia la contraseña de una cuenta que ya existía.
