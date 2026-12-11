import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpEvent, HttpEventType } from '@angular/common/http';
import { Observable, catchError, from, map, switchMap, throwError } from 'rxjs';
import { ErrorFila, EstadoImportacion, ResumenImportacion, TablaImportable, TipoError } from '../models/importacion.model';
import { CABECERAS_SOAP, URL_SOAP, comoError, escapar, hijos, leerBase64, numero, primero, respuesta, sobre, texto } from './soap';

/**
 * Consumidor SOAP de la carga masiva de CSV. Todas las operaciones van al servicio web /ws
 * (contrato en /ws/concesionaria.wsdl): el archivo viaja dentro del mensaje SOAP en Base64.
 *
 *  ListarTablasImportacion · IniciarImportacion · ConsultarImportacion · ListarImportaciones
 */
@Injectable({
  providedIn: 'root'
})
export class ImportacionService {
  private readonly http = inject(HttpClient);

  tablas(): Observable<TablaImportable[]> {
    return this.llamar('ListarTablasImportacion').pipe(
      map((r) => hijos(r, 'tabla').map((t) => ({
        nombre: texto(t, 'nombre'),
        descripcion: texto(t, 'descripcion'),
        columnas: hijos(t, 'columna').map((c) => c.textContent ?? ''),
        opcionales: hijos(t, 'opcional').map((c) => c.textContent ?? ''),
        ignoradas: hijos(t, 'ignorada').map((c) => c.textContent ?? '')
      })))
    );
  }

  /** IniciarImportacion: envía el CSV en Base64 y emite el progreso de la subida. */
  iniciar(tabla: string, archivo: File): Observable<HttpEvent<ResumenImportacion>> {
    return from(leerBase64(archivo)).pipe(
      switchMap((base64) => this.http.post(URL_SOAP, sobre('IniciarImportacionRequest',
        `<kc:tabla>${escapar(tabla)}</kc:tabla>` +
        `<kc:nombreArchivo>${escapar(archivo.name)}</kc:nombreArchivo>` +
        `<kc:contenido>${base64}</kc:contenido>`), {
        headers: CABECERAS_SOAP,
        responseType: 'text',
        reportProgress: true,
        observe: 'events'
      })),
      map((evento): HttpEvent<ResumenImportacion> => evento.type === HttpEventType.Response
        ? evento.clone({ body: importacion(primero(respuesta(evento.body ?? '', 'IniciarImportacionResponse'), 'importacion')) })
        : evento as HttpEvent<never>),
      catchError((err) => throwError(() => comoError(err)))
    );
  }

  consultar(id: string): Observable<ResumenImportacion> {
    return this.llamar('ConsultarImportacion', `<kc:id>${escapar(id)}</kc:id>`).pipe(
      map((r) => importacion(primero(r, 'importacion')))
    );
  }

  recientes(): Observable<ResumenImportacion[]> {
    return this.llamar('ListarImportaciones').pipe(
      map((r) => hijos(r, 'importacion').map(importacion))
    );
  }

  /** Envía XxxRequest y devuelve el elemento XxxResponse; un SOAP Fault llega como error con su mensaje. */
  private llamar(operacion: string, contenido = ''): Observable<Element> {
    return this.http.post(URL_SOAP, sobre(`${operacion}Request`, contenido), {
      headers: CABECERAS_SOAP,
      responseType: 'text'
    }).pipe(
      map((xml) => respuesta(xml, `${operacion}Response`)),
      catchError((err) => throwError(() => comoError(err)))
    );
  }
}

function errorFila(el: Element): ErrorFila {
  return { fila: numero(el, 'fila'), tipo: texto(el, 'tipo') as TipoError, motivo: texto(el, 'motivo') };
}

function importacion(el: Element): ResumenImportacion {
  const erroresPorTipo: Partial<Record<TipoError, number>> = {};
  const primerErrorPorTipo: Partial<Record<TipoError, ErrorFila>> = {};
  for (const c of hijos(el, 'conteoErrores')) {
    const tipo = texto(c, 'tipo') as TipoError;
    erroresPorTipo[tipo] = numero(c, 'cantidad');
    const primer = hijos(c, 'primerError')[0];
    if (primer) {
      primerErrorPorTipo[tipo] = errorFila(primer);
    }
  }
  return {
    id: texto(el, 'id'),
    tabla: texto(el, 'tabla'),
    archivo: texto(el, 'archivo'),
    tamanoBytes: numero(el, 'tamanoBytes'),
    usuario: texto(el, 'usuario'),
    estado: texto(el, 'estado') as EstadoImportacion,
    mensaje: texto(el, 'mensaje'),
    totalRegistros: numero(el, 'totalRegistros'),
    procesados: numero(el, 'procesados'),
    insertados: numero(el, 'insertados'),
    errores: numero(el, 'errores'),
    erroresPorTipo,
    primerErrorPorTipo,
    porcentaje: numero(el, 'porcentaje'),
    duracionMs: numero(el, 'duracionMs'),
    registrosPorSegundo: numero(el, 'registrosPorSegundo'),
    creadaEn: texto(el, 'creadaEn'),
    iniciadaEn: texto(el, 'iniciadaEn') || null,
    finalizadaEn: texto(el, 'finalizadaEn') || null,
    detalleErrores: hijos(el, 'errorFila').map(errorFila),
    detalleLimite: numero(el, 'detalleLimite')
  };
}
