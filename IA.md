# Uso de inteligencia artificial

El uso de IA está permitido en este proyecto. Este documento explica qué hizo la IA, qué hizo el
estudiante y cómo se comprobó el resultado.

## 1. Herramienta y versión

- **Claude Code** (app de escritorio de Claude, pestaña Code) con el modelo **Claude Opus 5.5**
  (`claude-opus-5-5`), diciembre de 2026.

## 2. Reparto del trabajo

**El estudiante:**

- Eligió el tema (concesionaria de vehículos) y definió los requisitos a partir de la rúbrica del
  proyecto individual: entidades, roles, carga masiva y sistema externo.
- Definió la estructura del proyecto: una carpeta propia, separada del CRM Artesanal, organizada en
  `src/` (backend), `frontend/`, `simulador/`, `datos-csv/` y `docs/`.
- Preparó la base de datos y la conexión: instaló y configuró PostgreSQL, creó el usuario y la
  contraseña y los colocó en `.env` (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`,
  `ADMIN_PASSWORD`).
- Configuró la ejecución del backend en IntelliJ (puerto 8080) y del front con `ng serve` (puerto
  4200).
- Probó la aplicación a mano, revisó cada entrega de la IA y pidió los cambios (ver secciones 5 y 7).

**La IA:**

- Escribió `bd.sql` con sus restricciones (`UNIQUE`, `CHECK`, llaves foráneas) y la semilla.
- Implementó el backend en capas:
  - REST `/api/v1` con JWT y `ApiError` con errores por campo;
  - Bean Validation;
  - servicios de vehículos y ventas;
  - SOAP: consultar por VIN, registrar, CRUD y marcas;
  - carga masiva de CSV por SOAP.
- Construyó el front principal en Angular (formularios reactivos, inventario con búsqueda, filtros
  y paginación, ventas) y el simulador del sistema externo.
- Generó los archivos CSV de prueba (VIN y cédulas válidos), el modelo ER, la colección de
  Insomnia, las pruebas unitarias y el borrador de esta documentación.
- Agregó las mejoras de seguridad que pidió el estudiante:
  - hash BCrypt con sal propia por usuario, con migración de los hashes PBKDF2 anteriores;
  - revocación del token al cerrar sesión;
  - cierre automático de la sesión tras 20 segundos de inactividad.

## 3. Prompts usados

Se copian con la ortografía corregida; el contenido es el que escribió el estudiante.

**Prompt 1: mejoras de seguridad.**

> Necesito que integres las siguientes mejoras de seguridad en el proyecto personal que está
> nombrado como concesionaria-rest-soap. Primero, revisa la estructura existente y comprende cómo
> funcionan el registro, el inicio de sesión, la autenticación y el manejo de sesiones. Después,
> implementa los cambios directamente en el proyecto, respetando su arquitectura y tecnologías
> actuales.
>
> 1. **Hash de contraseñas.** Implementa un sistema seguro de hash para almacenar las contraseñas.
>    Utiliza BCrypt para generar los hashes. Nunca almacenes contraseñas en texto plano. Al iniciar
>    sesión, compara la contraseña ingresada con el hash almacenado mediante el mecanismo de
>    verificación de BCrypt. Asegúrate de que el proceso funcione correctamente tanto para el
>    registro como para el inicio de sesión.
> 2. **Salt de seguridad.** Implementa el uso de salt para proteger las contraseñas frente a ataques
>    mediante tablas precalculadas. Utiliza el mecanismo integrado de BCrypt para generar un salt
>    aleatorio y único para cada contraseña. No reutilices salts entre usuarios ni los generes
>    manualmente si BCrypt ya los administra. Verifica que cada contraseña tenga su propio hash y
>    salt, y que el sistema pueda verificar correctamente las contraseñas almacenadas.
> 3. **Cierre automático de sesión por inactividad.** La sesión debe cerrarse después de exactamente
>    20 segundos sin actividad del usuario. Detecta movimientos del mouse, clics, pulsaciones de
>    teclado y desplazamiento; cada interacción válida debe reiniciar el contador. Al cerrar la
>    sesión, elimina o invalida correctamente la autenticación y las credenciales de sesión,
>    redirige al usuario a la pantalla de inicio de sesión, muestra un mensaje que indique que la
>    sesión se cerró por inactividad y evita que pueda seguir usando páginas protegidas.
> 4. **Integración y pruebas.** Integra estas funcionalidades con el sistema de autenticación
>    existente, sin crear un segundo inicio de sesión ni duplicar funcionalidades. Mantén la
>    compatibilidad con la base de datos actual; si hay que modificar su estructura, hazlo de forma
>    controlada y documentada. Comprueba que el registro guarde las contraseñas con hash, que el
>    inicio de sesión funcione, que dos usuarios tengan salts diferentes, que la sesión se cierre a
>    los 20 segundos y el contador se reinicie al interactuar, y que las rutas protegidas no
>    permitan el acceso después del cierre.
> 5. **Restricciones.** No cambies el diseño visual, los colores, los componentes ni la distribución
>    de las interfaces. No elimines funcionalidades existentes ni modifiques módulos que no estén
>    relacionados. Respeta la arquitectura, los patrones de diseño y las tecnologías del proyecto, y
>    evita duplicar código.
>
> No te limites a explicar cómo hacerlo: implementa todos los cambios directamente en el código. Al
> finalizar, presenta un resumen de los archivos modificados, las tecnologías utilizadas y las
> pruebas realizadas.

**Prompt 2: crear el proyecto.**

> Ya, entonces hagamos lo de la concesionaria en una carpeta nueva y deja el proyecto de CRM
> Artesanal por si acaso.

**Prompt 3: revisar contra la rúbrica.**

> ¿En el PDF no habla de que la página tiene que tener roles?

**Prompt 4: preparar la defensa.**

> Explícame el proyecto concesionaria-rest-soap para poder defenderlo: dónde se ubica cada parte
> principal del proyecto, según la rúbrica del proyecto individual que te envié en PDF.

**Prompt 5: publicar el proyecto.**

> Quiero que me ayudes a subir mi proyecto personal concesionaria-rest-soap a un repositorio de
> Git.

## 4. Qué generó la IA

- `bd.sql`: tablas `marca`, `vehiculo`, `venta` y `usuarios`, restricciones y semilla.
- Paquetes:
  - `marca/`, `vehiculo/` y `venta/`;
  - `seguridad/` (JWT);
  - `importacion/`;
  - `shared/`: `ApiError`, validación y excepciones;
  - `config/RestExceptionHandler`;
  - los endpoints SOAP con su `concesionaria.xsd`.
- En Angular: el front `frontend/` (Kilómetro Cero) y el simulador `simulador/` (RutaAndina).
- `datos-csv/generar_csv.py`, `docs/` (modelo ER y colección de Insomnia) y el borrador de
  `README.md` y `IA.md`.

## 5. Qué revisó y cambió el estudiante

- **Separó los proyectos:** pidió crear la concesionaria en una carpeta nueva y conservar el CRM
  Artesanal intacto como respaldo.
- **Revisó contra la rúbrica:** comparó el proyecto con la rúbrica individual en PDF. Así notó que
  faltaban los roles de usuario y pidió agregarlos (prompt 3).
- **Base de datos:** preparó la base `kilometro_cero` en su PostgreSQL, separada de la base
  `concesionaria` que ya tenía, y la cargó con `bd.sql`.
- **Seguridad:** definió los requisitos de seguridad del prompt 1 (BCrypt, salt único, cierre por
  inactividad de 20 segundos, sin cambios visuales) y revisó el resultado.
- **Pruebas manuales:**
  - levantó el backend en IntelliJ y el front con `ng serve`;
  - probó el inicio de sesión, el registro con cédula, el inventario, las ventas y la carga masiva
    desde el simulador;
  - revisó las respuestas en Insomnia.
- **Publicación:** eligió la cuenta de GitHub para el repositorio y comprobó que `.env` no se
  subiera.

## 6. Errores de la IA detectados y cómo se corrigieron

**Error 1: la fecha de ingreso llegaba vacía por SOAP.** La IA definió `fechaIngreso` del mensaje
SOAP como `LocalDate`. JAXB no sabe convertir ese tipo sin un adaptador, así que la respuesta de
`ConsultarVehiculoPorVin` traía `<fechaIngreso/>` vacío.

- *Cómo se detectó:* al probar la operación en el simulador, el campo "Ingreso" aparecía en blanco,
  aunque en la base sí había fecha.
- *Corrección:* en la clase SOAP `VehiculoSoap` el campo pasó a ser `String` con el formato ISO
  (`2026-11-20`); el contrato sigue declarándolo `xs:date`.

**Error 2: el front quedaba en blanco.** En `app.component.ts` la IA declaró el formulario de venta
antes de la señal `vehiculoVenta`, y el validador del formulario la usaba. Como en TypeScript los
campos de una clase se inicializan en orden, al crear el formulario la señal todavía no existía, y
la consola mostraba `this.vehiculoVenta is not a function`.

- *Cómo se detectó:* al abrir la página no se veía nada y la consola del navegador mostraba el
  error.
- *Corrección:* se movió la declaración de la señal antes de los formularios.

**Error 3: una fecha imposible daba un 400 sin decir qué campo.** Con `"fechaIngreso":
"2026-02-30"` el backend respondía 400 con `campos` vacío, porque el error ocurre al leer el JSON,
antes de Bean Validation.

- *Cómo se detectó:* con la petición **13 Fecha imposible** de la colección de Insomnia.
- *Corrección:* `RestExceptionHandler` busca el campo en la excepción de Jackson y responde
  `{"fechaIngreso": "La fecha de ingreso no es una fecha válida (formato AAAA-MM-DD)."}`.

## 7. Qué se hizo sin IA

- **Idea y requisitos:**
  - la elección del tema;
  - la lectura de la rúbrica del proyecto individual;
  - la decisión de qué pedirle a la IA en cada paso.
- **Estructura:**
  - la separación del proyecto en su propia carpeta;
  - la organización en backend, front, simulador, datos de prueba y documentación.
- **Base de datos y conexión:**
  - la instalación y configuración de PostgreSQL;
  - las credenciales;
  - el archivo `.env` con sus valores reales, que no se sube a Git;
  - la configuración de ejecución en IntelliJ.
- **Pruebas manuales:** las hechas en IntelliJ, en el navegador y en Insomnia.
