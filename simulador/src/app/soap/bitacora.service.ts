import { Injectable, signal } from '@angular/core';

export interface MensajeSoap {
  operacion: string;
  peticion: string;
  respuesta: string;
  estado: number;
  fault: boolean;
  fecha: Date;
}

const MAXIMO = 8;
const RECORTE = 3000;

/** Últimos mensajes SOAP intercambiados con la concesionaria, para verlos en pantalla. */
@Injectable({
  providedIn: 'root'
})
export class BitacoraSoapService {
  readonly mensajes = signal<MensajeSoap[]>([]);

  registrar(m: MensajeSoap): void {
    const recortado = { ...m, peticion: recortar(m.peticion), respuesta: recortar(m.respuesta) };
    this.mensajes.update((lista) => [recortado, ...lista].slice(0, MAXIMO));
  }

  limpiar(): void {
    this.mensajes.set([]);
  }
}

/** El CSV viaja en Base64 dentro del sobre: se recorta para no llenar la pantalla. */
function recortar(xml: string): string {
  return xml.length > RECORTE ? `${xml.slice(0, RECORTE)}… [${(xml.length - RECORTE).toLocaleString('es-EC')} caracteres más]` : xml;
}
