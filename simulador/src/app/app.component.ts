import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { CargaCsvComponent } from './carga-csv/carga-csv.component';
import { VehiculoSoapService } from './soap/vehiculo-soap.service';
import { BitacoraSoapService } from './soap/bitacora.service';
import { mensajeDe } from './soap/soap';
import { MarcaConcesionaria, VehiculoConcesionaria } from './models/vehiculo.model';

type Vista = 'consultar' | 'registrar' | 'csv';

interface Resultado {
  ok: boolean;
  mensaje: string;
  vehiculo?: VehiculoConcesionaria;
}

function hoy(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

/**
 * RutaAndina Importaciones: sistema externo simulado. No comparte código ni estilos con la
 * concesionaria y solo se comunica con ella por SOAP (/ws). El formulario de envío solo exige
 * los campos obligatorios: las reglas de negocio (VIN, placa, año, precio, VIN único) las aplica
 * la concesionaria y, si algo no las cumple, responde un SOAP Fault que se muestra aquí.
 */
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, CargaCsvComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly soap = inject(VehiculoSoapService);
  readonly bitacora = inject(BitacoraSoapService);

  readonly urlConcesionaria = 'http://localhost:4200';
  vista = signal<Vista>('consultar');
  enviando = signal(false);
  consulta = signal<Resultado | null>(null);
  registro = signal<Resultado | null>(null);
  marcas = signal<MarcaConcesionaria[]>([]);
  errorMarcas = signal<string | null>(null);

  readonly consultaForm = this.fb.group({
    vin: ['', Validators.required]
  });

  readonly registroForm = this.fb.group({
    vin: ['', Validators.required],
    placa: [''],
    marca: ['', Validators.required],
    modelo: ['', Validators.required],
    anio: ['', Validators.required],
    color: ['', Validators.required],
    kilometraje: ['0', Validators.required],
    precio: ['', Validators.required],
    fechaIngreso: [hoy(), Validators.required]
  });

  ngOnInit(): void {
    // Kilómetro Cero enlaza aquí con ?vista=csv para abrir directo la carga masiva.
    const pedida = new URLSearchParams(window.location.search).get('vista');
    if (pedida === 'consultar' || pedida === 'registrar' || pedida === 'csv') {
      this.vista.set(pedida);
    }
    this.cargarMarcas();
  }

  /** El catálogo de marcas también se pide por SOAP (ListarMarcas). */
  cargarMarcas(): void {
    this.errorMarcas.set(null);
    this.soap.listarMarcas().subscribe({
      next: (m) => this.marcas.set(m),
      error: (err: HttpErrorResponse) => this.errorMarcas.set(mensajeDe(err, 'No se pudo leer el catálogo de marcas.'))
    });
  }

  consultar(): void {
    if (this.consultaForm.invalid) {
      this.consultaForm.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.soap.consultarPorVin(this.consultaForm.getRawValue().vin.trim()).subscribe({
      next: (vehiculo) => {
        this.enviando.set(false);
        this.consulta.set({ ok: true, mensaje: 'Vehículo encontrado en la concesionaria.', vehiculo });
      },
      error: (err: HttpErrorResponse) => {
        this.enviando.set(false);
        this.consulta.set({ ok: false, mensaje: mensajeDe(err, 'No se pudo consultar a la concesionaria.') });
      }
    });
  }

  registrar(): void {
    if (this.registroForm.invalid) {
      this.registroForm.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.soap.registrar(this.registroForm.getRawValue()).subscribe({
      next: (vehiculo) => {
        this.enviando.set(false);
        this.registro.set({ ok: true, mensaje: `Recibido por la concesionaria con el n.º ${vehiculo.id}.`, vehiculo });
        // Se quita el foco antes de limpiar, para que el campo vacío no se marque como "tocado".
        (document.activeElement as HTMLElement | null)?.blur();
        this.registroForm.reset();
      },
      error: (err: HttpErrorResponse) => {
        this.enviando.set(false);
        this.registro.set({ ok: false, mensaje: mensajeDe(err, 'La concesionaria no aceptó el vehículo.') });
      }
    });
  }

  cambiarVista(v: Vista): void {
    this.vista.set(v);
  }

  /** Mensaje del campo obligatorio vacío (solo después de tocarlo). */
  falta(form: 'consulta' | 'registro', campo: string): boolean {
    const c = form === 'consulta' ? this.consultaForm.get(campo) : this.registroForm.get(campo);
    return !!c && c.invalid && c.touched;
  }

  textoOrigen(origen: string): string {
    return ({ CONCESIONARIA: 'Concesionaria', IMPORTADORA: 'RutaAndina (SOAP)', CARGA_CSV: 'Carga CSV' } as Record<string, string>)[origen] ?? origen;
  }

  textoEstado(estado: string): string {
    return ({ DISPONIBLE: 'Disponible', RESERVADO: 'Reservado', VENDIDO: 'Vendido' } as Record<string, string>)[estado] ?? estado;
  }
}
