import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError, map, throwError } from 'rxjs';
import { MarcaConcesionaria, VehiculoConcesionaria, VehiculoEntrada } from '../models/vehiculo.model';
import { CABECERAS_SOAP, URL_SOAP, comoError, escapar, hijos, numero, primero, respuesta, sobre, texto } from './soap';

/**
 * Operaciones de la concesionaria que usa la importadora: ListarMarcas, ConsultarVehiculoPorVin y
 * RegistrarVehiculo. La concesionaria aplica las mismas reglas que en REST; un dato inválido
 * vuelve como SOAP Fault.
 */
@Injectable({
  providedIn: 'root'
})
export class VehiculoSoapService {
  private readonly http = inject(HttpClient);

  listarMarcas(): Observable<MarcaConcesionaria[]> {
    return this.enviar('ListarMarcas', '').pipe(
      map((r) => hijos(r, 'marca').map((m) => ({ id: numero(m, 'id'), nombre: texto(m, 'nombre'), paisOrigen: texto(m, 'paisOrigen') })))
    );
  }

  consultarPorVin(vin: string): Observable<VehiculoConcesionaria> {
    return this.enviar('ConsultarVehiculoPorVin', `<kc:vin>${escapar(vin)}</kc:vin>`)
      .pipe(map((r) => vehiculo(primero(r, 'vehiculo'))));
  }

  registrar(v: VehiculoEntrada): Observable<VehiculoConcesionaria> {
    const campos = (Object.keys(v) as (keyof VehiculoEntrada)[])
      .filter((k) => k !== 'placa' || v.placa.trim() !== '')
      .map((k) => `<kc:${k}>${escapar(v[k])}</kc:${k}>`)
      .join('');
    return this.enviar('RegistrarVehiculo', `<kc:vehiculo>${campos}</kc:vehiculo>`)
      .pipe(map((r) => vehiculo(primero(r, 'vehiculo'))));
  }

  private enviar(operacion: string, contenido: string): Observable<Element> {
    return this.http.post(URL_SOAP, sobre(`${operacion}Request`, contenido), { headers: CABECERAS_SOAP, responseType: 'text' }).pipe(
      map((xml) => respuesta(xml, `${operacion}Response`)),
      catchError((err) => throwError(() => comoError(err)))
    );
  }
}

function vehiculo(el: Element): VehiculoConcesionaria {
  return {
    id: numero(el, 'id'),
    vin: texto(el, 'vin'),
    placa: texto(el, 'placa'),
    marca: texto(el, 'marca'),
    modelo: texto(el, 'modelo'),
    anio: numero(el, 'anio'),
    color: texto(el, 'color'),
    kilometraje: numero(el, 'kilometraje'),
    precio: numero(el, 'precio'),
    fechaIngreso: texto(el, 'fechaIngreso'),
    estado: texto(el, 'estado'),
    origen: texto(el, 'origen')
  };
}
