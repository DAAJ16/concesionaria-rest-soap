import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { LoginRequest, RegistroRequest, SesionResponse, UsuarioSesion, ValidacionCedulaResponse } from '../models/auth.model';
import { TokenService } from './token.service';

/** Acceso a la concesionaria por REST (/api/v1/auth) con JWT. */
@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly tokens = inject(TokenService);
  private readonly authUrl = '/api/v1/auth';

  login(credenciales: LoginRequest): Observable<SesionResponse> {
    return this.http.post<SesionResponse>(`${this.authUrl}/login`, credenciales)
      .pipe(tap((r) => this.tokens.guardar(r.token)));
  }

  registrar(datos: RegistroRequest): Observable<SesionResponse> {
    return this.http.post<SesionResponse>(`${this.authUrl}/registro`, datos)
      .pipe(tap((r) => this.tokens.guardar(r.token)));
  }

  /** Paso previo al registro: el backend valida la cédula y verifica que no esté registrada. */
  validarCedula(cedula: string): Observable<ValidacionCedulaResponse> {
    return this.http.get<ValidacionCedulaResponse>(`${this.authUrl}/validar-cedula`, {
      params: new HttpParams().set('cedula', cedula)
    });
  }

  /** Usuario del token guardado (401 si no hay token o ya venció). */
  sesion(): Observable<UsuarioSesion> {
    return this.http.get<UsuarioSesion>(`${this.authUrl}/sesion`);
  }

  hayToken(): boolean {
    return this.tokens.obtener() !== null;
  }

  /**
   * Borra el token de esta pestaña y pide al backend que lo revoque, para que no sirva aunque
   * alguien lo haya copiado. Se borra primero: la pantalla de acceso no espera al servidor.
   */
  cerrarSesion(): void {
    const token = this.tokens.obtener();
    this.tokens.borrar();
    if (token) {
      this.http.post<void>(`${this.authUrl}/logout`, null, { headers: { Authorization: `Bearer ${token}` } })
        .subscribe({ error: () => undefined });
    }
  }
}
