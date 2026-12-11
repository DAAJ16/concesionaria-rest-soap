import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { TokenService } from './token.service';

/**
 * Agrega "Authorization: Bearer <jwt>" a cada llamada a la API REST. Si el backend responde
 * 401 en una ruta protegida, borra el token y avisa que la sesión expiró.
 */
export const tokenInterceptor: HttpInterceptorFn = (req, next) => {
  const tokens = inject(TokenService);
  const token = tokens.obtener();
  const peticion = token && req.url.startsWith('/api/v1/')
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;
  return next(peticion).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && token && !req.url.startsWith('/api/v1/auth/login')) {
        tokens.borrar();
        tokens.sesionExpirada.set(true);
      }
      return throwError(() => err);
    })
  );
};
