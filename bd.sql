-- =====================================================================
-- Kilómetro Cero · Concesionaria — base de datos "kilometro_cero"
-- Corre desde cero y se puede ejecutar muchas veces: crea lo que falta y la
-- semilla no duplica datos. El backend lo ejecuta al arrancar (spring.sql.init).
--   psql -U postgres -d kilometro_cero -f bd.sql
-- =====================================================================

-- Catálogo de marcas (tabla relacionada: se usa en el select y en el listado)
CREATE TABLE IF NOT EXISTS marca (
    id          BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre      VARCHAR(40)  NOT NULL,
    pais_origen VARCHAR(40)  NOT NULL,
    CONSTRAINT uq_marca_nombre UNIQUE (nombre),
    CONSTRAINT ck_marca_nombre CHECK (btrim(nombre) <> ''),
    CONSTRAINT ck_marca_pais   CHECK (btrim(pais_origen) <> '')
);

-- Usuarios del sistema (vendedores). La contraseña se guarda como hash BCrypt, que lleva
-- dentro su propia sal aleatoria (ver la migración ck_usuarios_hash más abajo).
CREATE TABLE IF NOT EXISTS usuarios (
    id              BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL,
    rol             VARCHAR(20)  NOT NULL DEFAULT 'VENDEDOR',
    cedula          CHAR(10)     NOT NULL,
    creado_en       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_usuarios_username UNIQUE (username),
    CONSTRAINT uq_usuarios_cedula   UNIQUE (cedula),
    CONSTRAINT ck_usuarios_username CHECK (username ~ '^[a-z0-9._-]{3,50}$'),
    CONSTRAINT ck_usuarios_nombre   CHECK (btrim(nombre_completo) <> ''),
    CONSTRAINT ck_usuarios_rol      CHECK (rol IN ('VENDEDOR', 'JEFE_VENTAS', 'ADMIN')),
    CONSTRAINT ck_usuarios_cedula   CHECK (cedula ~ '^[0-9]{10}$')
);

-- Migración BCrypt (diciembre 2026). Antes ck_usuarios_hash solo aceptaba 'pbkdf2_sha256$%'.
-- Ahora acepta BCrypt ($2a$/$2b$/$2y$, coste de 2 dígitos, 22 caracteres de sal y 31 de hash)
-- y sigue aceptando los PBKDF2 que ya existan: el backend los cambia por BCrypt en el siguiente
-- inicio de sesión correcto. Borrar y volver a crear la restricción hace que el script siga
-- siendo idempotente tanto en una base nueva como en una que ya tenía la versión anterior.
ALTER TABLE usuarios DROP CONSTRAINT IF EXISTS ck_usuarios_hash;
ALTER TABLE usuarios ADD CONSTRAINT ck_usuarios_hash CHECK (
    password_hash ~ '^\$2[aby]\$[0-9]{2}\$[./A-Za-z0-9]{53}$'
    OR password_hash LIKE 'pbkdf2_sha256$%'
);

-- Vehículos del inventario (entidad principal, CRUD completo)
CREATE TABLE IF NOT EXISTS vehiculo (
    id            BIGINT        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    vin           CHAR(17)      NOT NULL,
    placa         VARCHAR(8),
    marca_id      BIGINT        NOT NULL REFERENCES marca (id),
    modelo        VARCHAR(60)   NOT NULL,
    anio          SMALLINT      NOT NULL,
    color         VARCHAR(30)   NOT NULL,
    kilometraje   INTEGER       NOT NULL DEFAULT 0,
    precio        NUMERIC(10,2) NOT NULL,
    fecha_ingreso DATE          NOT NULL DEFAULT CURRENT_DATE,
    estado        VARCHAR(15)   NOT NULL DEFAULT 'DISPONIBLE',
    origen        VARCHAR(20)   NOT NULL DEFAULT 'CONCESIONARIA',
    creado_en     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_vehiculo_vin    UNIQUE (vin),
    CONSTRAINT uq_vehiculo_placa  UNIQUE (placa),
    -- VIN: 17 caracteres, sin I, O ni Q (norma ISO 3779)
    CONSTRAINT ck_vehiculo_vin    CHECK (vin ~ '^[A-HJ-NPR-Z0-9]{17}$'),
    -- Placa de Ecuador ABC-1234; un vehículo nuevo todavía no tiene placa
    CONSTRAINT ck_vehiculo_placa  CHECK (placa IS NULL OR placa ~ '^[A-Z]{3}-[0-9]{3,4}$'),
    CONSTRAINT ck_vehiculo_modelo CHECK (btrim(modelo) <> ''),
    CONSTRAINT ck_vehiculo_color  CHECK (btrim(color) <> ''),
    CONSTRAINT ck_vehiculo_anio   CHECK (anio BETWEEN 1990 AND 2027),
    CONSTRAINT ck_vehiculo_km     CHECK (kilometraje BETWEEN 0 AND 2000000),
    CONSTRAINT ck_vehiculo_precio CHECK (precio > 0),
    CONSTRAINT ck_vehiculo_fecha  CHECK (fecha_ingreso >= DATE '2000-01-01'),
    CONSTRAINT ck_vehiculo_estado CHECK (estado IN ('DISPONIBLE', 'RESERVADO', 'VENDIDO')),
    -- De dónde llegó el registro: front, sistema externo (SOAP) o carga masiva
    CONSTRAINT ck_vehiculo_origen CHECK (origen IN ('CONCESIONARIA', 'IMPORTADORA', 'CARGA_CSV'))
);
CREATE INDEX IF NOT EXISTS ix_vehiculo_marca  ON vehiculo (marca_id);
CREATE INDEX IF NOT EXISTS ix_vehiculo_estado ON vehiculo (estado);

-- Ventas: se registran en una transacción junto con el cambio de estado del vehículo
CREATE TABLE IF NOT EXISTS venta (
    id               BIGINT        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    vehiculo_id      BIGINT        NOT NULL REFERENCES vehiculo (id),
    usuario_id       BIGINT        NOT NULL REFERENCES usuarios (id),
    comprador_cedula CHAR(10)      NOT NULL,
    comprador_nombre VARCHAR(120)  NOT NULL,
    fecha_venta      DATE          NOT NULL,
    precio_final     NUMERIC(10,2) NOT NULL,
    creado_en        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- Un vehículo se vende una sola vez
    CONSTRAINT uq_venta_vehiculo UNIQUE (vehiculo_id),
    CONSTRAINT ck_venta_cedula   CHECK (comprador_cedula ~ '^[0-9]{10}$'),
    CONSTRAINT ck_venta_nombre   CHECK (btrim(comprador_nombre) <> ''),
    CONSTRAINT ck_venta_precio   CHECK (precio_final > 0),
    CONSTRAINT ck_venta_fecha    CHECK (fecha_venta >= DATE '2000-01-01')
);
CREATE INDEX IF NOT EXISTS ix_venta_usuario ON venta (usuario_id);

-- ============================== Semilla ==============================
INSERT INTO marca (nombre, pais_origen) VALUES
    ('Toyota', 'Japón'), ('Chevrolet', 'Estados Unidos'), ('Kia', 'Corea del Sur'),
    ('Hyundai', 'Corea del Sur'), ('Mazda', 'Japón'), ('Nissan', 'Japón'),
    ('Ford', 'Estados Unidos'), ('Volkswagen', 'Alemania'), ('Renault', 'Francia'),
    ('Great Wall', 'China')
ON CONFLICT DO NOTHING;

-- Contraseña de demostración de los vendedores: Concesionaria2026.
-- La del usuario admin la fija el backend al arrancar con la variable ADMIN_PASSWORD.
-- Cada usuario tiene su propio hash BCrypt (misma clave, sal distinta). Si la base ya tenía la
-- semilla anterior (un mismo hash PBKDF2 para todos), esos usuarios pasan a su hash BCrypt.
WITH semilla (username, password_hash, nombre_completo, rol, cedula) AS (VALUES
    ('carla.mena', '$2a$10$6Kh9Hq8cTSHqI3mODVwUHOcsPen5RsgGc6aTBbNci6OMavCUO0/Gm', 'Carla Mena Robalino', 'VENDEDOR', '1740123458'),
    ('luis.vera', '$2a$10$ZmovL/uuYnN6rVILCexotOUe3.mZgbgyfe/E5ESjcvsUublobjfyW', 'Luis Vera Cando', 'VENDEDOR', '0940123458'),
    ('sofia.rivas', '$2a$10$U1k2gu2HkHMuo0fagK8dGunHDL52teoICAH21s3HD7ZI.YmBIqHOu', 'Sofía Rivas Ortega', 'VENDEDOR', '0140123456'),
    ('marco.paredes', '$2a$10$fgu9RrPm1vzgdTKhA2oR0.Vr5RqA7T6MN7e8qXEpD2L/0pQGAIZHS', 'Marco Paredes Villacís', 'JEFE_VENTAS', '1840123457'),
    ('admin', '$2a$10$S4BgK.MEZ8Nx2Oc8nSPJAOgMn3nA4amen19gQvprOovIAbsD5MCJy', 'Administración Kilómetro Cero', 'ADMIN', '1040123455')
),
migrados AS (
    UPDATE usuarios u SET password_hash = s.password_hash
    FROM semilla s
    WHERE u.username = s.username
      AND u.password_hash = 'pbkdf2_sha256$310000$7tbCvDg/zpHgxU48Pea7hA==$r+v/otw3s/1G1qK+Dk6KBsgpWYYkrPMQOcBEUUM6DVY='
)
INSERT INTO usuarios (username, password_hash, nombre_completo, rol, cedula)
SELECT username, password_hash, nombre_completo, rol, cedula FROM semilla
ON CONFLICT DO NOTHING;

INSERT INTO vehiculo (vin, placa, marca_id, modelo, anio, color, kilometraje, precio, fecha_ingreso, estado, origen)
SELECT v.vin, v.placa, v.marca_id, v.modelo, v.anio, v.color, v.kilometraje, v.precio, v.fecha_ingreso, v.estado, v.origen
FROM (VALUES
    ('JTDXK2DEG0D830166', NULL, (SELECT id FROM marca WHERE nombre = 'Toyota'), 'Corolla', 2024, 'Blanco', 0, 27990.00, DATE '2026-10-02', 'DISPONIBLE', 'CONCESIONARIA'),
    ('9BGESF4DHRD996030', 'PCD-4821', (SELECT id FROM marca WHERE nombre = 'Chevrolet'), 'Onix', 2023, 'Rojo', 18500, 16450.00, DATE '2026-08-14', 'DISPONIBLE', 'CONCESIONARIA'),
    ('KNAJV3KHWMG993518', NULL, (SELECT id FROM marca WHERE nombre = 'Kia'), 'Sportage', 2025, 'Gris', 0, 34990.00, DATE '2026-11-20', 'RESERVADO', 'IMPORTADORA'),
    ('KMHEDP84X66543231', 'GBA-7316', (SELECT id FROM marca WHERE nombre = 'Hyundai'), 'Tucson', 2022, 'Negro', 42000, 24800.00, DATE '2026-05-03', 'VENDIDO', 'CONCESIONARIA'),
    ('JM1W8Y5VEH9625276', 'ABC-1023', (SELECT id FROM marca WHERE nombre = 'Mazda'), 'CX-30', 2024, 'Azul', 9800, 29900.00, DATE '2026-06-21', 'VENDIDO', 'CONCESIONARIA'),
    ('3N1CEXYZ86E147104', 'PBX-3390', (SELECT id FROM marca WHERE nombre = 'Nissan'), 'Kicks', 2023, 'Plata', 21000, 19990.00, DATE '2026-07-09', 'VENDIDO', 'CONCESIONARIA'),
    ('8AF5V1ZB6ZL917034', NULL, (SELECT id FROM marca WHERE nombre = 'Ford'), 'Ranger', 2025, 'Blanco', 0, 41500.00, DATE '2026-09-01', 'VENDIDO', 'IMPORTADORA'),
    ('9BWJS228FL5684268', 'TCA-2209', (SELECT id FROM marca WHERE nombre = 'Volkswagen'), 'T-Cross', 2024, 'Gris', 5000, 26700.00, DATE '2026-09-18', 'VENDIDO', 'CONCESIONARIA'),
    ('93YU3Z1RKFM233079', 'IBD-5520', (SELECT id FROM marca WHERE nombre = 'Renault'), 'Duster', 2022, 'Verde', 55000, 15900.00, DATE '2026-04-11', 'DISPONIBLE', 'CONCESIONARIA'),
    ('LGWMTVAK30X289078', NULL, (SELECT id FROM marca WHERE nombre = 'Great Wall'), 'Poer', 2025, 'Negro', 0, 32990.00, DATE '2026-11-28', 'DISPONIBLE', 'IMPORTADORA')
) AS v (vin, placa, marca_id, modelo, anio, color, kilometraje, precio, fecha_ingreso, estado, origen)
ON CONFLICT DO NOTHING;

INSERT INTO venta (vehiculo_id, usuario_id, comprador_cedula, comprador_nombre, fecha_venta, precio_final)
SELECT * FROM (VALUES
    ((SELECT id FROM vehiculo WHERE vin = 'KMHEDP84X66543231'), (SELECT id FROM usuarios WHERE username = 'carla.mena'), '1712345675', 'Andrea Salinas Mora', DATE '2026-06-02', 24300.00),
    ((SELECT id FROM vehiculo WHERE vin = 'JM1W8Y5VEH9625276'), (SELECT id FROM usuarios WHERE username = 'luis.vera'), '0912345675', 'Roberto Cedeño Plaza', DATE '2026-07-15', 29500.00),
    ((SELECT id FROM vehiculo WHERE vin = '3N1CEXYZ86E147104'), (SELECT id FROM usuarios WHERE username = 'carla.mena'), '0112345673', 'Gabriela Vintimilla', DATE '2026-08-01', 19500.00),
    ((SELECT id FROM vehiculo WHERE vin = '8AF5V1ZB6ZL917034'), (SELECT id FROM usuarios WHERE username = 'marco.paredes'), '1312345679', 'Fernando Zambrano', DATE '2026-09-25', 41000.00),
    ((SELECT id FROM vehiculo WHERE vin = '9BWJS228FL5684268'), (SELECT id FROM usuarios WHERE username = 'sofia.rivas'), '1812345674', 'Valeria Núñez Lara', DATE '2026-10-10', 26200.00)
) AS v
WHERE NOT EXISTS (SELECT 1 FROM venta)
ON CONFLICT DO NOTHING;
