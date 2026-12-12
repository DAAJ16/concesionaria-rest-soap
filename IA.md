# Uso de inteligencia artificial

> Las secciones 4 y 6 las tiene que escribir el estudiante: describen lo que **tú** cambiaste y
> lo que **tú** escribiste sin IA. Reemplaza los textos marcados con ✍️ antes de entregar.

## 1. Herramienta y versión

- **Claude Code** (app de escritorio de Claude, pestaña Code) con el modelo **Claude Opus 5.5**
  (`claude-opus-5-5`), diciembre de 2026.

## 2. Para qué se usó

- Proponer el tema (concesionaria de vehículos) y el diseño: tablas `marca`, `vehiculo`, `venta`
  y `usuarios`, la venta como transacción "todo o nada" y el sistema externo simulado
  (RutaAndina Importaciones).
- Escribir `bd.sql` con sus restricciones (`UNIQUE`, `CHECK`, FK) y la semilla.
- Implementar el backend en capas: REST `/api/v1` con JWT, `ApiError` con errores por campo, Bean
  Validation, servicios de vehículos y ventas, SOAP (consultar por VIN, registrar, CRUD, marcas) y
  la carga masiva de CSV por SOAP.
- Construir el front principal en Angular (formularios reactivos, inventario con búsqueda, filtros
  y paginación, ventas) y el simulador del sistema externo.
- Generar los archivos CSV de prueba (VIN y cédulas válidos), el modelo ER, la colección de
  Insomnia, las pruebas unitarias y esta documentación.
- Agregar las mejoras de seguridad: hash BCrypt con sal propia por usuario (con migración de los
  hashes PBKDF2 anteriores), revocación del token al cerrar sesión y cierre automático de la
  sesión tras 20 segundos de inactividad.

## 3. Tres prompts usados (copiados tal cual)

1. > hagamos la concesionaria

2. > en el pdf no hbala de q la pagina tiene q tener roles ?

3. > ya entonces hagamos lo de convcensionaria en una carpeta nueva  y deja el proyecto de crm artesanal por si acaso

## 4. Qué generó la IA y qué cambió el estudiante

**Generado por la IA:**

- `bd.sql` (tablas `marca`, `vehiculo`, `venta`, `usuarios`, restricciones y semilla).
- Paquetes `marca/`, `vehiculo/`, `venta/`, `seguridad/` (JWT), `importacion/`,
  `shared/` (`ApiError`, validación, excepciones), `config/RestExceptionHandler` y los endpoints
  SOAP con su `concesionaria.xsd`.
- En Angular: el front `frontend/` (Kilómetro Cero) y el simulador `simulador/` (RutaAndina).
- `datos-csv/generar_csv.py`, `docs/` (modelo ER y colección de Insomnia), `README.md` e `IA.md`.

**Cambios del estudiante:**

✍️ *Escribe aquí qué revisaste, qué modificaste y por qué (por ejemplo: textos de la interfaz,
datos de la semilla, reglas que ajustaste, pruebas que hiciste a mano en Insomnia o en el
navegador).*

## 5. Errores de la IA detectados y cómo se corrigieron

**Error 1: la fecha de ingreso llegaba vacía por SOAP.** La IA definió `fechaIngreso` del mensaje
SOAP como `LocalDate`. JAXB no sabe convertir ese tipo sin un adaptador, así que la respuesta de
`ConsultarVehiculoPorVin` traía `<fechaIngreso/>` vacío.

- *Cómo se detectó:* al probar la operación en el simulador, el campo "Ingreso" aparecía en blanco
  aunque en la base sí había fecha.
- *Corrección:* en la clase SOAP `VehiculoSoap` el campo pasó a ser `String` con el formato ISO
  (`2026-11-20`); el contrato sigue declarándolo `xs:date`.

**Error 2: el front quedaba en blanco.** En `app.component.ts` la IA declaró el formulario de venta
antes de la señal `vehiculoVenta`, y el validador del formulario la usaba. Como en TypeScript los
campos de una clase se inicializan en orden, al crear el formulario la señal todavía no existía y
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

## 6. Qué se escribió sin IA

✍️ *Escribe aquí qué partes hiciste tú sin ayuda (por ejemplo: la idea del proyecto, el diseño de
la base, pantallas, pruebas en Insomnia, la conclusión del README).*
