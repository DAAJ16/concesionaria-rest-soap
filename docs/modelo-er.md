# Modelo entidad-relación

![Modelo ER](modelo-er.svg)

```mermaid
erDiagram
    MARCA ||--o{ VEHICULO : "tiene"
    VEHICULO ||--o| VENTA : "se vende en"
    USUARIOS ||--o{ VENTA : "registra"
    MARCA {
        BIGINT id PK "GENERATED ALWAYS AS IDENTITY"
        VARCHAR(40) nombre UK "CHECK no vacío"
        VARCHAR(40) pais_origen "CHECK no vacío"
    }
    VEHICULO {
        BIGINT id PK "GENERATED ALWAYS AS IDENTITY"
        CHAR(17) vin UK "CHECK 17 caracteres sin I, O ni Q"
        VARCHAR(8) placa UK "CHECK ABC-1234 o NULL (vehículo nuevo)"
        BIGINT marca_id FK "NOT NULL"
        VARCHAR(60) modelo "CHECK no vacío"
        SMALLINT anio "CHECK 1990-2027"
        VARCHAR(30) color "CHECK no vacío"
        INTEGER kilometraje "CHECK 0-2000000"
        NUMERIC(10_2) precio "CHECK mayor que 0"
        DATE fecha_ingreso "CHECK desde 2000-01-01"
        VARCHAR(15) estado "CHECK DISPONIBLE | RESERVADO | VENDIDO"
        VARCHAR(20) origen "CHECK CONCESIONARIA | IMPORTADORA | CARGA_CSV"
        TIMESTAMP creado_en "NOT NULL"
    }
    VENTA {
        BIGINT id PK "GENERATED ALWAYS AS IDENTITY"
        BIGINT vehiculo_id FK "UNIQUE: se vende una sola vez"
        BIGINT usuario_id FK "vendedor que inició sesión"
        CHAR(10) comprador_cedula "CHECK 10 dígitos"
        VARCHAR(120) comprador_nombre "CHECK no vacío"
        DATE fecha_venta "CHECK desde 2000-01-01"
        NUMERIC(10_2) precio_final "CHECK mayor que 0"
        TIMESTAMP creado_en "NOT NULL"
    }
    USUARIOS {
        BIGINT id PK "GENERATED ALWAYS AS IDENTITY"
        VARCHAR(50) username UK "CHECK formato"
        VARCHAR(255) password_hash "CHECK bcrypt (o pbkdf2 anterior)"
        VARCHAR(120) nombre_completo "CHECK no vacío"
        VARCHAR(20) rol "CHECK VENDEDOR | JEFE_VENTAS | ADMIN"
        CHAR(10) cedula UK "CHECK 10 dígitos"
        TIMESTAMP creado_en "NOT NULL"
    }
```

| Tabla | Clave natural (UNIQUE) | Relación |
|---|---|---|
| `marca` | `nombre` | 1 marca → N vehículos |
| `vehiculo` | `vin`, `placa` | `marca_id` → `marca.id` |
| `venta` | `vehiculo_id` | `vehiculo_id` → `vehiculo.id` (0..1), `usuario_id` → `usuarios.id` |
| `usuarios` | `username`, `cedula` | 1 usuario → N ventas |

Cómo se usan las relaciones en el front:

- El inventario muestra la marca de cada vehículo (JOIN) y el filtro de marcas es un `<select>`
  cargado desde `GET /api/v1/marcas`.
- La vista **Ventas** muestra el vehículo vendido y el vendedor (JOIN con `vehiculo`, `marca` y
  `usuarios`). El vendedor no se elige en el formulario: sale del token JWT.
- Un vehículo con venta no se puede eliminar: la FK lo impide y el backend responde 409.
