import { Injectable, signal } from '@angular/core';

const CLAVE = 'km0.token';

/**
 * Guarda el JWT de la sesión. Se usa sessionStorage: el token dura lo que la pestaña
 * y no queda en el equipo al cerrarla.
 */
@Injectable({
  providedIn: 'root'
})
export class TokenService {
  /** Se pone en true cuando el backend responde 401 (token vencido o inválido). */
  readonly sesionExpirada = signal(false);

  obtener(): string | null {
    return sessionStorage.getItem(CLAVE);
  }

  guardar(token: string): void {
    sessionStorage.setItem(CLAVE, token);
    this.sesionExpirada.set(false);
  }

  borrar(): void {
    sessionStorage.removeItem(CLAVE);
  }
}
