import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { Marca } from '../models/api.model';
import { FiltroVehiculos, PaginaVehiculos, VehiculoRequest, VehiculoResponse } from '../models/vehiculo.model';

/** CRUD del inventario por REST (/api/v1/vehiculos). El token lo agrega tokenInterceptor. */
@Injectable({
  providedIn: 'root'
})
export class VehiculoService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/v1/vehiculos';

  /** GET /api/v1/vehiculos?buscar=&marca=&estado=&pagina=&tamano= (total en X-Total-Count). */
  listar(f: FiltroVehiculos): Observable<PaginaVehiculos> {
    let params = new HttpParams().set('pagina', f.pagina).set('tamano', f.tamano);
    if (f.buscar.trim()) {
      params = params.set('buscar', f.buscar.trim());
    }
    if (f.marca) {
      params = params.set('marca', f.marca);
    }
    if (f.estado) {
      params = params.set('estado', f.estado);
    }
    return this.http.get<VehiculoResponse[]>(this.apiUrl, { params, observe: 'response' }).pipe(
      map((r) => ({ vehiculos: r.body ?? [], total: Number(r.headers.get('X-Total-Count') ?? r.body?.length ?? 0) }))
    );
  }

  obtener(id: number): Observable<VehiculoResponse> {
    return this.http.get<VehiculoResponse>(`${this.apiUrl}/${id}`);
  }

  registrar(datos: VehiculoRequest): Observable<VehiculoResponse> {
    return this.http.post<VehiculoResponse>(this.apiUrl, datos);
  }

  actualizar(id: number, datos: VehiculoRequest): Observable<VehiculoResponse> {
    return this.http.put<VehiculoResponse>(`${this.apiUrl}/${id}`, datos);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  /** GET /api/v1/marcas: catálogo para el filtro y el formulario (tabla relacionada). */
  marcas(): Observable<Marca[]> {
    return this.http.get<Marca[]>('/api/v1/marcas');
  }
}
