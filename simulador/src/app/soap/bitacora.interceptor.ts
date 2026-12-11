import { HttpErrorResponse, HttpEventType, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { tap } from 'rxjs';
import { BitacoraSoapService } from './bitacora.service';

/**
 * Guarda en la bitácora cada sobre SOAP enviado a /ws y lo que respondió la concesionaria.
 * El sondeo de ConsultarImportacion (cada segundo) no se registra.
 */
export const bitacoraInterceptor: HttpInterceptorFn = (req, next) => {
  const cuerpo = typeof req.body === 'string' ? req.body : '';
  const operacion = /<kc:(\w+)Request/.exec(cuerpo)?.[1];
  if (!req.url.startsWith('/ws') || !operacion || operacion === 'ConsultarImportacion') {
    return next(req);
  }
  const bitacora = inject(BitacoraSoapService);
  return next(req).pipe(
    tap({
      next: (evento) => {
        if (evento.type === HttpEventType.Response) {
          bitacora.registrar({ operacion, peticion: cuerpo, respuesta: String(evento.body ?? ''), estado: evento.status, fault: false, fecha: new Date() });
        }
      },
      error: (err: HttpErrorResponse) => {
        bitacora.registrar({
          operacion, peticion: cuerpo, estado: err.status, fault: true, fecha: new Date(),
          respuesta: typeof err.error === 'string' ? err.error : (err.message ?? '')
        });
      }
    })
  );
};
