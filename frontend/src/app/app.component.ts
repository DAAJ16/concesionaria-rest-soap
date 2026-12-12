import { Component, DestroyRef, OnInit, computed, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AbstractControl, FormGroup, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { debounceTime, distinctUntilChanged, switchMap, of, catchError } from 'rxjs';
import { VehiculoService } from './services/vehiculo.service';
import { VentaService } from './services/venta.service';
import { AuthService } from './services/auth.service';
import { TokenService } from './services/token.service';
import { InactividadService } from './services/inactividad.service';
import { ApiError, Marca } from './models/api.model';
import { EstadoVehiculo, Origen, VehiculoRequest, VehiculoResponse } from './models/vehiculo.model';
import { VentaResponse } from './models/venta.model';
import { UsuarioSesion } from './models/auth.model';
import {
  PATRON_COLOR, PATRON_ENTERO, PATRON_NOMBRE, PATRON_PLACA, PATRON_PRECIO, PATRON_USUARIO, PATRON_VIN,
  cedulaValidator, fechaEntre, hoy, mensajeError
} from './utils/validadores';

const TAMANO_PAGINA = 20;
const FECHA_MINIMA = '2000-01-01';
const MENSAJE_INACTIVIDAD = 'La sesión se cerró por 20 segundos de inactividad. Inicia sesión de nuevo.';

type Vista = 'inventario' | 'ventas';

/**
 * Front principal de Kilómetro Cero. Todos los formularios son reactivos (FormGroup + Validators):
 * cada campo muestra su error y Guardar queda deshabilitado mientras haya errores. Los errores
 * por campo que devuelve el backend (ApiError.campos) se muestran en el mismo campo.
 * Solo usa la API REST (/api/v1) con JWT.
 */
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit {
  private readonly vehiculoService = inject(VehiculoService);
  private readonly ventaService = inject(VentaService);
  private readonly authService = inject(AuthService);
  private readonly tokens = inject(TokenService);
  private readonly inactividad = inject(InactividadService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly hoy = hoy();
  readonly fechaMinima = FECHA_MINIMA;
  readonly anioMaximo = 2027;
  /** Pestaña de carga masiva del simulador RutaAndina (sistema externo, SOAP). */
  readonly urlCargaMasiva = 'http://localhost:4300/?vista=csv';
  /** Vehículo elegido en el panel de venta (va antes de ventaForm: su validador de fecha lo usa). */
  readonly vehiculoVenta = signal<VehiculoResponse | null>(null);

  // ---------- Formularios reactivos ----------
  readonly loginForm = this.fb.group({
    username: ['', Validators.required],
    password: ['', Validators.required]
  });

  readonly cedulaRegistroForm = this.fb.group({
    cedula: ['', [Validators.required, cedulaValidator]]
  });

  readonly registroForm = this.fb.group({
    nombre: ['', [Validators.required, Validators.maxLength(120)]],
    username: ['', [Validators.required, Validators.pattern(PATRON_USUARIO)]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]]
  });

  readonly vehiculoForm = this.fb.group({
    vin: ['', [Validators.required, Validators.pattern(PATRON_VIN)]],
    placa: ['', [Validators.pattern(PATRON_PLACA)]],
    marcaId: ['', Validators.required],
    modelo: ['', [Validators.required, Validators.maxLength(60)]],
    anio: ['', [Validators.required, Validators.pattern(PATRON_ENTERO), Validators.min(1990), Validators.max(2027)]],
    color: ['', [Validators.required, Validators.maxLength(30), Validators.pattern(PATRON_COLOR)]],
    kilometraje: ['0', [Validators.required, Validators.pattern(PATRON_ENTERO), Validators.max(2_000_000)]],
    precio: ['', [Validators.required, Validators.pattern(PATRON_PRECIO), Validators.min(0.01)]],
    fechaIngreso: [hoy(), [Validators.required, fechaEntre(() => FECHA_MINIMA, 'el año 2000')]],
    estado: ['DISPONIBLE' as 'DISPONIBLE' | 'RESERVADO']
  });

  readonly ventaForm = this.fb.group({
    vehiculoId: ['', Validators.required],
    compradorCedula: ['', [Validators.required, cedulaValidator]],
    compradorNombre: ['', [Validators.required, Validators.maxLength(120), Validators.pattern(PATRON_NOMBRE)]],
    fechaVenta: [hoy(), [Validators.required, fechaEntre(() => this.vehiculoVenta()?.fechaIngreso ?? FECHA_MINIMA, 'la fecha de ingreso del vehículo')]],
    precioFinal: ['', [Validators.required, Validators.pattern(PATRON_PRECIO), Validators.min(0.01)]]
  });

  /** Búsqueda del vehículo a vender (fuera del formulario: solo sirve para elegir). */
  readonly buscarVehiculoVenta = this.fb.control('');

  readonly buscarIdForm = this.fb.group({
    id: ['', [Validators.required, Validators.pattern(/^\d+$/), Validators.min(1)]]
  });

  readonly filtros = this.fb.group({
    buscar: [''],
    marca: [''],
    estado: ['']
  });

  // ---------- Estado ----------
  vista = signal<Vista>('inventario');
  vehiculos = signal<VehiculoResponse[]>([]);
  totalVehiculos = signal(0);
  pagina = signal(0);
  marcas = signal<Marca[]>([]);
  cargando = signal(false);
  guardando = signal(false);
  backendConectado = signal(true);
  vehiculoConsultado = signal<VehiculoResponse | null>(null);
  vehiculoEditando = signal<VehiculoResponse | null>(null);
  panelVehiculo = signal(false);

  ventas = signal<VentaResponse[]>([]);
  totalVentas = signal(0);
  paginaVentas = signal(0);
  cargandoVentas = signal(false);
  panelVenta = signal(false);
  candidatosVenta = signal<VehiculoResponse[]>([]);

  mensajeExito = signal<string | null>(null);
  mensajeError = signal<string | null>(null);
  private temporizadorAviso: ReturnType<typeof setTimeout> | null = null;

  modoRegistro = signal(false);
  verificandoSesion = signal(true);
  procesandoAuth = signal(false);
  usuarioActual = signal<UsuarioSesion | null>(null);
  cedulaValidada = signal<string | null>(null);
  validandoCedula = signal(false);
  errorLogin = signal<string | null>(null);

  totalPaginas = computed(() => Math.max(1, Math.ceil(this.totalVehiculos() / TAMANO_PAGINA)));
  rango = computed(() => this.calcularRango(this.pagina(), this.totalVehiculos()));
  totalPaginasVentas = computed(() => Math.max(1, Math.ceil(this.totalVentas() / TAMANO_PAGINA)));
  rangoVentas = computed(() => this.calcularRango(this.paginaVentas(), this.totalVentas()));
  sumaPaginaVentas = computed(() => this.ventas().reduce((s, v) => s + Number(v.precioFinal), 0));

  constructor() {
    // Si el backend responde 401 (token vencido), se vuelve a la pantalla de acceso.
    effect(() => {
      if (this.tokens.sesionExpirada() && this.usuarioActual()) {
        this.salir('Tu sesión expiró. Inicia sesión de nuevo.');
      }
    });
    this.destroyRef.onDestroy(() => this.inactividad.detener());
  }

  ngOnInit(): void {
    this.filtros.valueChanges
      .pipe(debounceTime(300),
        distinctUntilChanged((a, b) => a.buscar === b.buscar && a.marca === b.marca && a.estado === b.estado),
        takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.pagina.set(0);
        this.cargarVehiculos();
      });

    // Buscador del panel de venta: muestra hasta 8 vehículos que todavía se pueden vender.
    this.buscarVehiculoVenta.valueChanges
      .pipe(debounceTime(250), distinctUntilChanged(),
        switchMap((texto) => texto.trim().length < 2
          ? of({ vehiculos: [] as VehiculoResponse[], total: 0 })
          : this.vehiculoService.listar({ buscar: texto, marca: '', estado: '', pagina: 0, tamano: 12 })
            .pipe(catchError(() => of({ vehiculos: [] as VehiculoResponse[], total: 0 })))),
        takeUntilDestroyed(this.destroyRef))
      .subscribe((r) => this.candidatosVenta.set(r.vehiculos.filter((v) => v.estado !== 'VENDIDO').slice(0, 8)));

    if (!this.authService.hayToken()) {
      this.verificandoSesion.set(false);
      return;
    }
    // Recargar la página no revive una sesión que ya había pasado el límite de inactividad.
    if (this.inactividad.vencioAntesDeRecargar()) {
      this.verificandoSesion.set(false);
      this.salir(MENSAJE_INACTIVIDAD, true);
      return;
    }
    this.authService.sesion().subscribe({
      next: (usuario) => this.entrar(usuario),
      error: () => {
        this.authService.cerrarSesion();
        this.verificandoSesion.set(false);
      }
    });
  }

  // ---------- Mensajes por campo ----------
  error(form: FormGroup, campo: string, etiqueta: string, formato?: string): string | null {
    const control = form.get(campo);
    return control && control.invalid && (control.touched || control.dirty) ? mensajeError(control, etiqueta, formato) : null;
  }

  cambiarVista(vista: Vista): void {
    this.vista.set(vista);
    if (vista === 'ventas') {
      this.cargarVentas();
    } else {
      this.cargarVehiculos();
    }
  }

  // ---------- Inventario ----------
  cargarVehiculos(): void {
    this.cargando.set(true);
    const f = this.filtros.getRawValue();
    this.vehiculoService.listar({ ...f, pagina: this.pagina(), tamano: TAMANO_PAGINA }).subscribe({
      next: (r) => {
        this.vehiculos.set(r.vehiculos);
        this.totalVehiculos.set(r.total);
        this.backendConectado.set(true);
        this.cargando.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.cargando.set(false);
        this.backendConectado.set(err.status !== 0);
        if (err.status !== 401) {
          this.mostrarAlertaError(this.extraerMensajeError(err, 'No se pudo cargar el inventario.'));
        }
      }
    });
  }

  irAPagina(pagina: number): void {
    if (pagina < 0 || pagina >= this.totalPaginas()) {
      return;
    }
    this.pagina.set(pagina);
    this.cargarVehiculos();
  }

  filtrarEstado(estado: string): void {
    this.filtros.controls.estado.setValue(estado);
  }

  nuevoVehiculo(): void {
    this.limpiarAlertas();
    this.vehiculoEditando.set(null);
    this.vehiculoForm.reset();
    this.panelVehiculo.set(true);
    this.enfocar('vin');
  }

  seleccionarParaEditar(v: VehiculoResponse): void {
    this.limpiarAlertas();
    this.vehiculoEditando.set(v);
    this.vehiculoForm.reset({
      vin: v.vin, placa: v.placa ?? '', marcaId: String(v.marcaId), modelo: v.modelo, anio: String(v.anio),
      color: v.color, kilometraje: String(v.kilometraje), precio: Number(v.precio).toFixed(2),
      fechaIngreso: v.fechaIngreso, estado: v.estado === 'RESERVADO' ? 'RESERVADO' : 'DISPONIBLE'
    });
    this.panelVehiculo.set(true);
    this.enfocar('vin');
  }

  cerrarPanelVehiculo(): void {
    this.panelVehiculo.set(false);
    this.vehiculoEditando.set(null);
    this.vehiculoForm.reset();
  }

  guardarVehiculo(): void {
    if (this.vehiculoForm.invalid) {
      this.vehiculoForm.markAllAsTouched();
      return;
    }
    const v = this.vehiculoForm.getRawValue();
    const payload: VehiculoRequest = {
      vin: v.vin.trim(), placa: v.placa.trim(), marcaId: Number(v.marcaId), modelo: v.modelo.trim(),
      anio: Number(v.anio), color: v.color.trim(), kilometraje: Number(v.kilometraje), precio: Number(v.precio),
      fechaIngreso: v.fechaIngreso, estado: v.estado
    };
    const editando = this.vehiculoEditando();
    this.guardando.set(true);
    const peticion = editando === null
      ? this.vehiculoService.registrar(payload)
      : this.vehiculoService.actualizar(editando.id, payload);
    peticion.subscribe({
      next: (r) => {
        this.guardando.set(false);
        this.cerrarPanelVehiculo();
        this.mostrarAlertaExito(editando === null
          ? `${r.marca} ${r.modelo} ${r.anio} ingresó al inventario como n.º ${r.id}.`
          : `Cambios guardados para el ${r.marca} ${r.modelo}.`);
        if (this.vehiculoConsultado()?.id === r.id) {
          this.vehiculoConsultado.set(r);
        }
        this.cargarVehiculos();
      },
      error: (err: HttpErrorResponse) => {
        this.guardando.set(false);
        // Los errores por campo del backend (400 / 409) se muestran en el campo.
        if (!this.marcarErroresDelServidor(this.vehiculoForm, err)) {
          this.mostrarAlertaError(this.extraerMensajeError(err, 'No se pudo guardar el vehículo.'));
        }
      }
    });
  }

  eliminarVehiculo(v: VehiculoResponse): void {
    if (!window.confirm(`¿Seguro que deseas eliminar el vehículo n.º ${v.id} (${v.marca} ${v.modelo}, VIN ${v.vin})?`)) {
      return;
    }
    this.limpiarAlertas();
    this.vehiculoService.eliminar(v.id).subscribe({
      next: () => {
        if (this.vehiculoConsultado()?.id === v.id) {
          this.vehiculoConsultado.set(null);
        }
        this.mostrarAlertaExito(`El ${v.marca} ${v.modelo} salió del inventario.`);
        this.cargarVehiculos();
      },
      error: (err: HttpErrorResponse) =>
        this.mostrarAlertaError(this.extraerMensajeError(err, 'No se pudo eliminar el vehículo.'))
    });
  }

  buscarPorId(): void {
    if (this.buscarIdForm.invalid) {
      this.buscarIdForm.markAllAsTouched();
      return;
    }
    this.limpiarAlertas();
    const id = Number(this.buscarIdForm.controls.id.value);
    this.vehiculoService.obtener(id).subscribe({
      next: (v) => this.vehiculoConsultado.set(v),
      error: (err: HttpErrorResponse) => {
        this.vehiculoConsultado.set(null);
        this.mostrarAlertaError(this.extraerMensajeError(err, `No hay ningún vehículo con el n.º ${id}.`));
      }
    });
  }

  cerrarDetalleConsulta(): void {
    this.vehiculoConsultado.set(null);
    this.buscarIdForm.reset();
  }

  /** Placa mientras se escribe, ya normalizada (pcd4821 → PCD-4821). */
  placaVistaPrevia(): string | null {
    const c = this.vehiculoForm.controls.placa;
    const p = c.value.trim().toUpperCase().replace('-', '');
    return c.valid && p ? `${p.substring(0, 3)}-${p.substring(3)}` : null;
  }

  // ---------- Ventas ----------
  cargarVentas(): void {
    this.cargandoVentas.set(true);
    this.ventaService.listar(this.paginaVentas(), TAMANO_PAGINA).subscribe({
      next: (r) => {
        this.ventas.set(r.ventas);
        this.totalVentas.set(r.total);
        this.backendConectado.set(true);
        this.cargandoVentas.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.cargandoVentas.set(false);
        this.backendConectado.set(err.status !== 0);
        if (err.status !== 401) {
          this.mostrarAlertaError(this.extraerMensajeError(err, 'No se pudo cargar el registro de ventas.'));
        }
      }
    });
  }

  irAPaginaVentas(pagina: number): void {
    if (pagina < 0 || pagina >= this.totalPaginasVentas()) {
      return;
    }
    this.paginaVentas.set(pagina);
    this.cargarVentas();
  }

  /** Abre el panel de venta; si viene un vehículo, queda elegido. */
  abrirVenta(v: VehiculoResponse | null = null): void {
    this.limpiarAlertas();
    this.ventaForm.reset();
    this.buscarVehiculoVenta.reset();
    this.candidatosVenta.set([]);
    this.vehiculoVenta.set(null);
    if (v) {
      this.elegirVehiculoVenta(v);
    }
    this.panelVenta.set(true);
    this.enfocar(v ? 'compradorCedula' : 'buscarVehiculo');
  }

  elegirVehiculoVenta(v: VehiculoResponse): void {
    this.vehiculoVenta.set(v);
    this.ventaForm.patchValue({ vehiculoId: String(v.id), precioFinal: Number(v.precio).toFixed(2) });
    // La fecha mínima cambió: se vuelve a validar la fecha de venta.
    this.ventaForm.controls.fechaVenta.updateValueAndValidity();
    this.candidatosVenta.set([]);
  }

  cambiarVehiculoVenta(): void {
    this.vehiculoVenta.set(null);
    this.ventaForm.patchValue({ vehiculoId: '' });
    this.buscarVehiculoVenta.reset();
  }

  cerrarPanelVenta(): void {
    this.panelVenta.set(false);
    this.vehiculoVenta.set(null);
    this.ventaForm.reset();
  }

  registrarVenta(): void {
    if (this.ventaForm.invalid) {
      this.ventaForm.markAllAsTouched();
      return;
    }
    const v = this.ventaForm.getRawValue();
    this.guardando.set(true);
    this.ventaService.registrar({
      vehiculoId: Number(v.vehiculoId), compradorCedula: v.compradorCedula.trim(),
      compradorNombre: v.compradorNombre.trim(), fechaVenta: v.fechaVenta, precioFinal: Number(v.precioFinal)
    }).subscribe({
      next: (r) => {
        this.guardando.set(false);
        this.cerrarPanelVenta();
        this.mostrarAlertaExito(`Venta n.º ${r.id} registrada: ${r.vehiculo} para ${r.compradorNombre}.`);
        if (this.vehiculoConsultado()?.id === r.vehiculoId) {
          this.vehiculoService.obtener(r.vehiculoId).subscribe({ next: (x) => this.vehiculoConsultado.set(x) });
        }
        if (this.vista() === 'ventas') {
          this.paginaVentas.set(0);
          this.cargarVentas();
        } else {
          this.cargarVehiculos();
        }
      },
      error: (err: HttpErrorResponse) => {
        this.guardando.set(false);
        if (!this.marcarErroresDelServidor(this.ventaForm, err)) {
          this.mostrarAlertaError(this.extraerMensajeError(err, 'No se pudo registrar la venta.'));
        } else if (err.status === 409) {
          // Otro vendedor lo vendió primero: se pide elegir otro vehículo.
          this.mostrarAlertaError(this.extraerMensajeError(err, 'El vehículo ya fue vendido.'));
        }
      }
    });
  }

  // ---------- Acceso ----------
  iniciarSesion(): void {
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }
    this.errorLogin.set(null);
    this.procesandoAuth.set(true);
    this.authService.login(this.loginForm.getRawValue()).subscribe({
      next: (r) => {
        this.procesandoAuth.set(false);
        this.loginForm.reset();
        this.entrar(r.usuario);
        this.mostrarAlertaExito(`Hola, ${r.usuario.nombre}.`);
      },
      error: (err: HttpErrorResponse) => {
        this.procesandoAuth.set(false);
        this.errorLogin.set(this.extraerMensajeError(err, 'Usuario o contraseña incorrectos.'));
      }
    });
  }

  /** Paso 1 del registro: valida la cédula (en el formulario y en el backend). */
  validarCedulaRegistro(): void {
    if (this.cedulaRegistroForm.invalid) {
      this.cedulaRegistroForm.markAllAsTouched();
      return;
    }
    this.errorLogin.set(null);
    this.validandoCedula.set(true);
    const cedula = this.cedulaRegistroForm.controls.cedula.value.trim();
    this.authService.validarCedula(cedula).subscribe({
      next: () => {
        this.validandoCedula.set(false);
        this.cedulaValidada.set(cedula);
      },
      error: (err: HttpErrorResponse) => {
        this.validandoCedula.set(false);
        this.cedulaRegistroForm.controls.cedula.setErrors({ servidor: this.extraerMensajeError(err, 'No se pudo validar la cédula.') });
      }
    });
  }

  cambiarCedulaRegistro(): void {
    this.cedulaValidada.set(null);
  }

  registrarUsuario(): void {
    const cedula = this.cedulaValidada();
    if (!cedula || this.registroForm.invalid) {
      this.registroForm.markAllAsTouched();
      return;
    }
    this.errorLogin.set(null);
    this.procesandoAuth.set(true);
    const v = this.registroForm.getRawValue();
    this.authService.registrar({ username: v.username.trim(), password: v.password, nombre: v.nombre.trim(), cedula }).subscribe({
      next: (r) => {
        this.procesandoAuth.set(false);
        this.registroForm.reset();
        this.cedulaRegistroForm.reset();
        this.cedulaValidada.set(null);
        this.entrar(r.usuario);
        this.mostrarAlertaExito(`Cuenta creada. Bienvenido, ${r.usuario.nombre}.`);
      },
      error: (err: HttpErrorResponse) => {
        this.procesandoAuth.set(false);
        if (!this.marcarErroresDelServidor(this.registroForm, err)) {
          this.errorLogin.set(this.extraerMensajeError(err, 'No se pudo crear la cuenta.'));
        }
      }
    });
  }

  cerrarSesion(): void {
    this.salir('Sesión cerrada.');
  }

  cambiarModo(registro: boolean): void {
    this.modoRegistro.set(registro);
    this.errorLogin.set(null);
  }

  // ---------- Presentación ----------
  iniciales(nombre: string): string {
    return nombre.trim().split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p.charAt(0).toUpperCase()).join('');
  }

  textoRol(rol: string): string {
    return ({ VENDEDOR: 'Vendedor', JEFE_VENTAS: 'Jefe de ventas', ADMIN: 'Administrador' } as Record<string, string>)[rol] ?? rol;
  }

  textoEstado(estado: EstadoVehiculo): string {
    return { DISPONIBLE: 'Disponible', RESERVADO: 'Reservado', VENDIDO: 'Vendido' }[estado] ?? estado;
  }

  textoOrigen(origen: Origen): string {
    return { CONCESIONARIA: 'Concesionaria', IMPORTADORA: 'RutaAndina', CARGA_CSV: 'Carga CSV' }[origen] ?? origen;
  }

  /** Color aproximado para la muestra junto al nombre del color. */
  muestraColor(color: string): string {
    const c = color.toLowerCase();
    const tabla: [string, string][] = [
      ['blanc', '#f4f4f1'], ['negr', '#1b1c1f'], ['gris', '#8a8f98'], ['plat', '#c3c7cd'], ['roj', '#b3261e'],
      ['azul', '#1f4fa0'], ['verd', '#2f6b45'], ['amarill', '#e6b422'], ['naranj', '#e0701f'], ['caf', '#6b4a32'],
      ['marr', '#6b4a32'], ['beige', '#d9c7a3'], ['vino', '#6d1f33'], ['dorad', '#c2a14d'], ['celeste', '#7fb3df']
    ];
    return tabla.find(([k]) => c.includes(k))?.[1] ?? '#a7abb3';
  }

  // ---------- Internos ----------
  /** Pone el cursor en el primer campo del panel recién abierto (autofocus no actúa en contenido dinámico). */
  private enfocar(id: string): void {
    setTimeout(() => document.getElementById(id)?.focus());
  }

  private calcularRango(pagina: number, total: number): { desde: number; hasta: number } {
    const desde = total === 0 ? 0 : pagina * TAMANO_PAGINA + 1;
    return { desde, hasta: Math.min(total, (pagina + 1) * TAMANO_PAGINA) };
  }

  private entrar(usuario: UsuarioSesion): void {
    this.usuarioActual.set(usuario);
    this.verificandoSesion.set(false);
    this.vista.set('inventario');
    this.cargarVehiculos();
    this.vehiculoService.marcas().subscribe({ next: (m) => this.marcas.set(m) });
    this.inactividad.iniciar(() => this.salir(MENSAJE_INACTIVIDAD, true));
  }

  /**
   * Único cierre de sesión (botón, token vencido o inactividad): revoca y borra el token y
   * vuelve a la pantalla de acceso. Con enPantallaDeAcceso el mensaje queda fijo en esa
   * pantalla, porque quien estuvo inactivo no alcanzaría a ver un aviso temporal.
   */
  private salir(mensaje: string, enPantallaDeAcceso = false): void {
    this.inactividad.detener();
    this.authService.cerrarSesion();
    this.usuarioActual.set(null);
    this.panelVehiculo.set(false);
    this.panelVenta.set(false);
    this.vehiculos.set([]);
    this.totalVehiculos.set(0);
    this.ventas.set([]);
    this.vehiculoConsultado.set(null);
    this.loginForm.reset();
    if (enPantallaDeAcceso) {
      this.modoRegistro.set(false);
      this.errorLogin.set(mensaje);
    } else {
      this.mostrarAlertaExito(mensaje);
    }
  }

  /** Pone en cada campo el error que devolvió el backend. Devuelve true si marcó alguno. */
  private marcarErroresDelServidor(form: FormGroup, err: HttpErrorResponse): boolean {
    const campos = (err.error as ApiError | null)?.campos ?? {};
    let marcados = false;
    for (const [campo, mensaje] of Object.entries(campos)) {
      const control: AbstractControl | null = form.get(campo);
      if (control) {
        control.setErrors({ servidor: mensaje });
        control.markAsTouched();
        marcados = true;
      }
    }
    return marcados;
  }

  private limpiarAlertas(): void {
    this.mensajeExito.set(null);
    this.mensajeError.set(null);
  }

  private mostrarAlertaExito(msg: string): void {
    this.mensajeExito.set(msg);
    this.mensajeError.set(null);
    if (this.temporizadorAviso) {
      clearTimeout(this.temporizadorAviso);
    }
    this.temporizadorAviso = setTimeout(() => this.mensajeExito.set(null), 4500);
  }

  private mostrarAlertaError(msg: string): void {
    this.mensajeError.set(msg);
    this.mensajeExito.set(null);
  }

  private extraerMensajeError(err: HttpErrorResponse, porDefecto: string): string {
    if (err.status === 0) {
      return 'No hay conexión con el servidor. Comprueba que Spring Boot y PostgreSQL estén encendidos.';
    }
    const cuerpo = err.error as ApiError | null;
    return cuerpo && typeof cuerpo === 'object' && cuerpo.mensaje ? cuerpo.mensaje : `${porDefecto} (HTTP ${err.status})`;
  }
}
