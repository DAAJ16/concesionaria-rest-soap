import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { PaginaVentas, VentaRequest, VentaResponse } from '../models/venta.model';

/** Ventas por REST (/api/v1/ventas). El backend las registra en una transacción "todo o nada". */
@Injectable({
  providedIn: 'root'
})
export class VentaService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/v1/ventas';

  listar(pagina: number, tamano: number): Observable<PaginaVentas> {
    const params = new HttpParams().set('pagina', pagina).set('tamano', tamano);
    return this.http.get<VentaResponse[]>(this.apiUrl, { params, observe: 'response' }).pipe(
      map((r) => ({ ventas: r.body ?? [], total: Number(r.headers.get('X-Total-Count') ?? r.body?.length ?? 0) }))
    );
  }

  registrar(datos: VentaRequest): Observable<VentaResponse> {
    return this.http.post<VentaResponse>(this.apiUrl, datos);
  }
}
