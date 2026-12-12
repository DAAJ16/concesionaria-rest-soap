# Kilómetro Cero · Concesionaria — REST + SOAP

Proyecto Personal de Lenguaje de Programación 2. Es el sistema de inventario y ventas de una
concesionaria de vehículos. Tiene dos formas de entrar:

| Aplicación | Carpeta | Puerto | Se comunica por |
|---|---|---|---|
| **Backend** Spring Boot 4 (Java 25) | `src/` | 8080 | — |
| **Front principal** "Kilómetro Cero" (Angular 19) | `frontend/` | 4200 | Solo **REST** `/api/v1` con **JWT** |
| **Simulador del sistema externo** "RutaAndina Importaciones" | `simulador/` | 4300 | Solo **SOAP** `/ws` |
| **Base de datos** PostgreSQL | `bd.sql` | 5432 | — |

El front principal y el simulador son dos aplicaciones separadas, cada una con su propio nombre,
su propio diseño y su propio puerto. Las dos usan los mismos servicios del backend.

## Requisitos

- JDK 25 o superior. Maven no hace falta, se usa `mvnw.cmd`.
- Node.js 20 o superior, con npm.
- PostgreSQL 14 o superior (probado con la 18).

## 1. Base de datos

```powershell
psql -U postgres -c "CREATE DATABASE kilometro_cero"
```

`bd.sql` crea las tablas `marca`, `vehiculo`, `venta` y `usuarios`, con sus restricciones, y
carga la semilla: 10 marcas, 10 vehículos, 5 ventas y 5 usuarios. El backend lo ejecuta solo al
arrancar (`spring.sql.init`). Es idempotente: se puede correr muchas veces sin duplicar datos.
También se puede ejecutar a mano:

```powershell
psql -U postgres -d kilometro_cero -f bd.sql
```

Modelo entidad-relación: [docs/modelo-er.md](docs/modelo-er.md) ([SVG](docs/modelo-er.svg)).

## 2. Variables de entorno (secretos)

Las credenciales, la clave del JWT y la contraseña del administrador **no están en el código ni
en Git**. Copia `.env.example` a `.env`, en la raíz del proyecto, y complétalo. `.env` está en
`.gitignore`.

```properties
DB_URL=jdbc:postgresql://localhost:5432/kilometro_cero
DB_USER=postgres
DB_PASSWORD=tu_contraseña
JWT_SECRET=una_clave_larga_y_aleatoria_de_al_menos_32_caracteres
ADMIN_PASSWORD=la_clave_del_usuario_admin
```

Spring lee el archivo con `spring.config.import=optional:file:.env[.properties]`. También se
pueden definir como variables de entorno del sistema operativo o en la configuración de ejecución
de IntelliJ. Al arrancar, `AdministradorInicial` guarda el hash de `ADMIN_PASSWORD` para el
usuario `admin` (solo si cambió).

## 3. Backend

Desde la raíz del proyecto. El directorio de trabajo debe ser la raíz, porque ahí están `.env` y
`bd.sql`.

```powershell
.\mvnw.cmd spring-boot:run
```

- API REST: http://localhost:8080/api/v1
- WSDL: http://localhost:8080/ws/concesionaria.wsdl

## 4. Front principal (REST)

```powershell
cd frontend; npm install; npm start
```

Abre http://localhost:4200. El proxy (`proxy.conf.json`) envía `/api` al 8080.
Para entrar se puede usar un vendedor de la semilla, por ejemplo `carla.mena` o `luis.vera`, o el
jefe de ventas `marco.paredes`, con la contraseña de demostración `Concesionaria2026`. El usuario
`admin` usa la contraseña de `ADMIN_PASSWORD`. También se puede crear una cuenta nueva (con cédula
ecuatoriana válida).

Qué se puede hacer:

- **Inventario**: buscar por VIN, placa, marca o modelo; filtrar por marca y por estado; paginar;
  crear, editar y eliminar vehículos. Cada fila muestra la placa, el estado y el origen
  (concesionaria, RutaAndina o carga CSV).
- **Ventas**: registrar la venta de un vehículo (cédula y nombre del comprador, fecha y precio
  final) y ver el historial con el total de la página. El vendedor es el usuario que inició sesión.
- **Carga masiva CSV** (enlace en la barra lateral, apartado *Integración*): abre la pestaña de
  carga masiva del simulador (http://localhost:4300/?vista=csv). La carga no se hace desde este
  front porque el front principal solo usa REST; los datos masivos llegan por SOAP desde el
  sistema externo.

`npm run build` compila el front dentro de `src/main/resources/static`, y así el jar también lo
sirve en http://localhost:8080.

## 5. Simulador del sistema externo (SOAP)

```powershell
cd simulador; npm install; npm start
```

Abre http://localhost:4300. Representa a **RutaAndina Importaciones**, una importadora ficticia que
entrega vehículos nuevos a la concesionaria y se integra con ella solo por SOAP. Tiene tres
pestañas:

- **Consultar por VIN**: llama a `ConsultarVehiculoPorVin`.
- **Enviar vehículo**: carga las marcas con `ListarMarcas` y llama a `RegistrarVehiculo`. El
  vehículo aparece en el inventario con origen *RutaAndina*.
- **Carga masiva CSV**: llama a `IniciarImportacion` y `ConsultarImportacion`, y muestra las
  estadísticas en vivo.

Abajo, la sección **Mensajes SOAP** muestra cada sobre enviado y la respuesta o el SOAP Fault.

## Arquitectura (capas + SOLID)

```
Angular (REST + JWT) ──> *RestController ─┐
                                          ├─> Service (interfaz) ─> Repository (interfaz, JdbcClient) ─> PostgreSQL
Simulador (SOAP) ─────> *SoapEndpoint ────┘
```

- **Controladores delgados.** Solo traducen HTTP/SOAP a llamadas del servicio y usan DTOs
  (`VehiculoDatos`, `VehiculoResponse`, `VentaDatos`, `VentaResponse`…). REST y SOAP llaman **al
  mismo servicio** (`VehiculoGestionService.registrar(datos, origen)`).
- **S**: validadores, mappers, hasher, servicio de tokens y repositorios separados.
  **O/D**: los servicios dependen de interfaces (`VehiculoRepository`, `VentaRepository`,
  `MarcaRepository`, `TokenService`, `PasswordHasher`). **L**: las pruebas usan repositorios en
  memoria. **I**: `VehiculoConsultaService` / `VehiculoGestionService`.
- **Transacción "todo o nada"**: `JdbcVentaRepository.registrar` usa `setAutoCommit(false)`,
  marca el vehículo como `VENDIDO` (solo si todavía no lo estaba) e inserta la venta. Si algo
  falla hace `rollback` y no queda ni la venta ni el cambio de estado.
- **Seguridad**: `JwtInterceptor` exige `Authorization: Bearer <token>` en `/api/v1/**`, excepto
  login, registro y validar cédula. El token es HS256, dura 8 horas y se firma con `JWT_SECRET`.
  El rol (`VENDEDOR`, `JEFE_VENTAS`, `ADMIN`) viaja en el token y se muestra en el front.
  Las contraseñas se guardan con BCrypt y la sesión se cierra a los 20 s sin actividad (ver
  [Seguridad de contraseñas y sesión](#seguridad-de-contraseñas-y-sesión)).
- **Errores**: `RestExceptionHandler` (`@RestControllerAdvice`) responde siempre un `ApiError`:

  ```json
  { "estado": 400, "error": "Bad Request", "mensaje": "Revise los campos marcados.",
    "ruta": "/api/v1/vehiculos", "fecha": "2026-12-10T15:00:00Z",
    "campos": { "vin": "El VIN debe tener 17 caracteres: letras y números, sin I, O ni Q." } }
  ```

## API REST (`/api/v1`)

| Método | Ruta | Respuesta |
|---|---|---|
| POST | `/auth/login` | 200 `{token, usuario}` · 401 credenciales incorrectas |
| GET | `/auth/validar-cedula?cedula=` | 200 · 400 cédula inválida · 409 ya registrada |
| POST | `/auth/registro` | 201 `{token, usuario}` · 400 · 409 |
| GET | `/auth/sesion` | 200 usuario del token · 401 |
| POST | `/auth/logout` | 204, el token queda revocado · 401 |
| GET | `/marcas` | 200 catálogo (tabla relacionada) |
| GET | `/vehiculos?buscar=&marca=&estado=&pagina=0&tamano=20` | 200 lista paginada, total en `X-Total-Count` |
| GET | `/vehiculos/{id}` | 200 · 404 |
| POST | `/vehiculos` | **201 + `Location`** · 400 con `campos` · **409** VIN o placa repetidos |
| PUT | `/vehiculos/{id}` | 200 · 400 · 404 · 409 |
| DELETE | `/vehiculos/{id}` | **204** · 404 · **409** si ya tiene una venta |
| GET | `/ventas?pagina=0&tamano=20` | 200 lista paginada, total en `X-Total-Count` |
| GET | `/ventas/{id}` | 200 · 404 |
| POST | `/ventas` | **201 + `Location`** · 400 con `campos` · **409** vehículo ya vendido |

Sin token, o con un token vencido o revocado, la respuesta es 401. Un JSON mal formado, una fecha imposible
(por ejemplo `2026-02-30`) o un id que no es número dan 400.

## Seguridad de contraseñas y sesión

**Hash con BCrypt.** `BcryptPasswordHasher` (la implementación de `PasswordHasher`) usa
`BCryptPasswordEncoder` de `spring-security-crypto` con coste 10 (2^10 rondas, unos 100 ms por
hash). Solo se agregó ese módulo criptográfico: la autenticación sigue siendo el JWT propio, sin
Spring Security completo. La contraseña nunca se guarda en texto plano.

- **Registro** (REST y SOAP, el mismo `UsuarioServiceImpl.registrar`): guarda `hash(clave)`,
  por ejemplo `$2a$10$6Kh9Hq8cTSHqI3mODVwUHOcsPen5RsgGc6aTBbNci6OMavCUO0/Gm`.
- **Login** (`autenticar`): `matches(clave, hash)` vuelve a calcular BCrypt con la sal y el coste
  que trae el propio hash y compara el resultado. Clave incorrecta = 401.
- **Límite**: BCrypt solo usa los primeros 72 bytes, así que el registro acepta de 8 a 72
  caracteres y rechaza con 400 una clave de más de 72 bytes (las tildes y la ñ ocupan 2).

**Sal por usuario.** BCrypt genera una sal aleatoria de 16 bytes en cada `hash()` y la guarda
dentro del resultado: `$2a$` versión, `10$` coste, 22 caracteres de sal y 31 de hash. No hay
columna de sal ni sal fija en el código. Dos usuarios con la misma contraseña quedan con hashes y
sales distintos (los cinco usuarios de demostración de `bd.sql` tienen la misma clave y cinco
hashes diferentes). Para comprobarlo:

```sql
SELECT username, substring(password_hash, 8, 22) AS sal FROM usuarios;
```

**Compatibilidad con la base anterior (migración controlada).** Antes el hash era PBKDF2
(`pbkdf2_sha256$...`) y la restricción `ck_usuarios_hash` solo aceptaba ese formato.

1. `bd.sql` borra y vuelve a crear `ck_usuarios_hash` para aceptar BCrypt y los PBKDF2 que ya
   existan. Es idempotente y el backend lo ejecuta al arrancar, así que la base se actualiza sola.
2. Los usuarios de demostración que tenían el hash PBKDF2 compartido de la semilla anterior pasan
   a su propio hash BCrypt (la contraseña sigue siendo `Concesionaria2026`).
3. Cualquier otra cuenta con hash PBKDF2 sigue entrando con su clave. En ese login correcto se
   reemplaza su hash por uno BCrypt (`PasswordHasher.necesitaActualizarse`). Lo mismo pasa con un
   BCrypt de coste menor a 10. `AdministradorInicial` hace lo mismo con `admin` al arrancar.
4. `Pbkdf2PasswordHasher` ya no es un bean: solo verifica hashes antiguos.

La carga masiva de `usuarios` acepta hashes BCrypt de coste 04 a 12 y los PBKDF2 anteriores, nunca
claves en texto plano. El tope de coste también se aplica al verificar: un hash de coste mayor no se
calcula (cada punto duplica el tiempo y un coste 31 bloquearía el servidor en cada login).

**Cierre de sesión por inactividad (20 s).** `InactividadService` (front) escucha `mousemove`,
`mousedown`, `click`, `keydown`, `scroll`, `wheel` y `touchstart`, en fase de captura para incluir
el scroll de los paneles. Cada interacción guarda la hora y así reinicia el contador.

- Si pasan 20 000 ms sin interacción, se llama al mismo `salir()` del botón **Cerrar sesión**:
  - se borra el token de `sessionStorage`;
  - el backend revoca el token (`POST /auth/logout`);
  - se limpian los datos en pantalla;
  - se vuelve a la pantalla de acceso con el mensaje *"La sesión se cerró por 20 segundos de
    inactividad."*, que queda fijo.
- **Pestaña en segundo plano**: al volver se revisa de inmediato, porque el navegador retrasa los
  temporizadores de las pestañas que no se ven.
- **Recarga**: recargar la página después del límite no revive la sesión.
- **Token revocado en el servidor**: cada JWT lleva un `jti` único. Al cerrar sesión, por el botón
  o por inactividad, `JwtTokenService.revocar` lo guarda en memoria hasta que el token vence.
  Desde ese momento cualquier ruta protegida responde 401, aunque alguien haya copiado el token.
  La lista vive en memoria, así que se pierde si se reinicia el backend.

## Validación en tres barreras

| Barrera | Dónde | Qué hace |
|---|---|---|
| 1. Front | `frontend/src/app/app.component.ts` (`FormGroup` + `Validators`, `utils/validadores.ts`) | Muestra un mensaje en cada campo (VIN, placa, año, precio, cédula del comprador…) y deja **Guardar** deshabilitado mientras haya errores. Los errores por campo que devuelve el backend (`ApiError.campos`) se muestran en el mismo campo. |
| 2. Back | `VehiculoDatos` y `VentaDatos` (Bean Validation + `@CedulaEcuatoriana`), `@Valid` en el controlador, `VehiculoValidator` y `VentaServiceImpl` en el servicio | 400 con los errores por campo. Reglas de negocio: la marca debe existir, un vehículo vendido no se vende otra vez, la fecha de venta no puede ser anterior al ingreso. Lo que llega por SOAP o CSV pasa por el **mismo** validador. |
| 3. BD | `bd.sql`: `UNIQUE` (VIN, placa, username, cédula, vehículo vendido), `CHECK` (formatos, rangos, estado, origen, rol), `NOT NULL`, FK | Si dos peticiones llegan a la vez, la base rechaza la segunda. Se traduce a **409** en REST y a **SOAP Fault** en SOAP. |

## SOAP

Endpoint `POST http://localhost:8080/ws` (`Content-Type: text/xml`). Contrato:
http://localhost:8080/ws/concesionaria.wsdl (`src/main/resources/soap/concesionaria.xsd`).

| Operación | Uso |
|---|---|
| `ConsultarVehiculoPorVin` | Operación **consultar** del sistema externo (clave natural) |
| `RegistrarVehiculo` | Operación **registrar**: guarda el vehículo con `origen = IMPORTADORA` |
| `ListarMarcas` | Catálogo de marcas (el simulador envía la marca por nombre) |
| `ListarVehiculos`, `ObtenerVehiculo`, `ActualizarVehiculo`, `EliminarVehiculo` | Resto del CRUD |
| `ValidarCedula`, `RegistrarUsuario`, `ConsultarUsuario` | Usuarios |
| `ListarTablasImportacion`, `IniciarImportacion`, `ConsultarImportacion`, `ListarImportaciones` | Carga masiva CSV |

Si un dato es inválido, está duplicado o no existe, la respuesta es un **SOAP Fault** `Client` con
el mismo mensaje que daría REST:

```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:kc="http://uio.edu/concesionaria/soap">
  <soapenv:Body>
    <kc:RegistrarVehiculoRequest>
      <kc:vehiculo>
        <kc:vin>KNAPH81BDT7123456</kc:vin><kc:marca>Kia</kc:marca><kc:modelo>Seltos</kc:modelo>
        <kc:anio>2026</kc:anio><kc:color>Rojo</kc:color><kc:kilometraje>0</kc:kilometraje>
        <kc:precio>29990.00</kc:precio><kc:fechaIngreso>2026-12-05</kc:fechaIngreso>
      </kc:vehiculo>
    </kc:RegistrarVehiculoRequest>
  </soapenv:Body>
</soapenv:Envelope>
```

## Colección de pruebas (Insomnia)

Importa `docs/insomnia-concesionaria.json` en Insomnia (*Import → From File*). Incluye:

- **REST**: login, sesión, marcas, el CRUD completo de vehículos, ventas y los casos de error 401,
  400 con `campos`, 409 (VIN repetido, vehículo ya vendido, eliminar un vehículo vendido), 404,
  fecha imposible y JSON mal formado. Ejecuta primero **01 Login**: las demás peticiones toman el
  token de su respuesta.
- **SOAP**: WSDL, marcas, consultar por VIN, registrar, los faults (año inválido, marca fuera del
  catálogo, VIN duplicado, VIN no registrado) y la carga CSV. **ConsultarImportacion** toma el id
  de la respuesta de **IniciarImportacion**.

## Carga masiva de archivos CSV (por SOAP)

Se hace desde la pestaña **Carga masiva CSV** del simulador. El archivo viaja en Base64 dentro de
`IniciarImportacion` y el servidor lo procesa en segundo plano. `ConsultarImportacion` devuelve en
vivo el estado, el tiempo, los procesados, los ingresados, los errores, los registros por segundo y
los errores por fila.

**Archivos de prueba** en `datos-csv/` (se regeneran con `python generar_csv.py`; los datos salen
siempre iguales, salvo el `password_hash` de cada usuario, que es un BCrypt con sal propia calculado
por `HashesBcrypt.java` con la misma librería del backend; requiere Java y haber compilado el
backend una vez):

| Archivo | Filas | Para qué |
|---|---|---|
| `vehiculo_5000.csv`, `vehiculo_10000.csv`, `vehiculo_100000.csv` | 5 000 / 10 000 / 100 000 | Inventario: VIN sin I, O ni Q, placas únicas (vacía en los vehículos nuevos), marca por nombre |
| `usuarios_5000.csv`, `usuarios_10000.csv`, `usuarios_100000.csv` | 5 000 / 10 000 / 100 000 | Cuentas con cédula válida y rol `VENDEDOR` o `JEFE_VENTAS` |
| `vehiculo_con_errores.csv` | 20 | 12 filas válidas y 8 con un error distinto cada una, para ver los avisos por fila |

Los VIN, las placas, los usuarios y las cédulas no se repiten entre archivos. Las cuentas
importadas entran con la contraseña `Concesionaria2026`. En las pruebas, 100 000 vehículos se
cargaron en unos 20 segundos (≈ 5 000 registros/s).

- Cada fila de `vehiculo` pasa por el mismo `VehiculoValidator` que REST y SOAP, se guarda con
  `origen = CARGA_CSV`, y la marca se busca en el catálogo. `usuarios` valida usuario, cédula,
  hash y rol.
- Los duplicados se detectan contra la base y dentro del archivo. Las filas válidas se guardan
  aunque otras fallen, y cada error indica la fila y el motivo.
- Un archivo mal formado (comillas sin cerrar, columnas de otra tabla) detiene la carga.
- Acepta coma o punto y coma, UTF-8 y archivos guardados desde Excel. El máximo es 60 MB.
- El historial de cargas está en memoria y se borra al reiniciar el servidor. Los datos importados
  quedan en la base.

## Pruebas

```powershell
.\mvnw.cmd test
```

Hay 28 pruebas unitarias:

- servicio de vehículos: CRUD con VIN y placa normalizados, errores por campo en el orden del
  formulario, VIN con letras prohibidas, marca inexistente, duplicados, un vehículo vendido sigue
  vendido al editarlo;
- servicio de ventas: la venta deja el vehículo vendido, cédula, fecha y precio;
- cédula;
- usuarios: el registro guarda BCrypt; dos usuarios con la misma clave tienen sales distintas; el
  login cambia un hash PBKDF2 por BCrypt; claves de más de 72 bytes;
- BCrypt: hash y verificación, sal distinta en cada hash, hashes anteriores;
- JWT: token válido, alterado, vencido, firmado con otra clave, revocado al cerrar sesión;
- lector CSV e importadores, incluido el hash BCrypt.

## Uso de IA

Ver [IA.md](IA.md).

## Conclusión

✍️ *Escribe aquí tu conclusión: qué aprendiste al separar REST y SOAP sobre el mismo servicio, al
validar en tres barreras, al registrar la venta en una transacción y al proteger la API con JWT,
qué te costó más y qué mejorarías.*
