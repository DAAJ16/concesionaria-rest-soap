import { Injectable, NgZone, inject } from '@angular/core';

/** Tiempo máximo sin interacción del usuario antes de cerrar la sesión. */
export const LIMITE_INACTIVIDAD_MS = 20_000;

/** Interacciones que cuentan como actividad (se escuchan en fase de captura para incluir el scroll interno). */
const EVENTOS = ['mousemove', 'mousedown', 'click', 'keydown', 'scroll', 'wheel', 'touchstart'] as const;
const CLAVE_ULTIMA_ACTIVIDAD = 'km0.actividad';
const OPCIONES: AddEventListenerOptions = { capture: true, passive: true };

/**
 * Cierre de sesión por inactividad. Cada interacción reinicia el contador; si pasan
 * LIMITE_INACTIVIDAD_MS sin ninguna, se llama al callback que recibió iniciar().
 *
 * Cada evento solo guarda la hora (no reprograma el temporizador), así que mover el mouse no
 * cuesta nada. El temporizador revisa cuánto falta y se vuelve a programar. Al volver a la
 * pestaña se revisa de inmediato, porque el navegador retrasa los temporizadores en segundo plano.
 * La hora también queda en sessionStorage para que recargar la página no reviva una sesión vencida.
 */
@Injectable({
  providedIn: 'root'
})
export class InactividadService {
  private readonly zona = inject(NgZone);
  private temporizador: ReturnType<typeof setTimeout> | null = null;
  private alExpirar: (() => void) | null = null;
  private ultimaActividad = 0;

  private readonly registrarActividad = (): void => {
    this.ultimaActividad = Date.now();
    sessionStorage.setItem(CLAVE_ULTIMA_ACTIVIDAD, String(this.ultimaActividad));
  };

  private readonly alCambiarVisibilidad = (): void => {
    if (document.visibilityState === 'visible') {
      this.comprobar();
    }
  };

  /** Empieza a vigilar la actividad (al iniciar sesión o al recuperar una sesión guardada). */
  iniciar(alExpirar: () => void): void {
    this.detener();
    this.alExpirar = alExpirar;
    this.registrarActividad();
    // Fuera de la zona de Angular: los eventos de mouse no disparan detección de cambios.
    this.zona.runOutsideAngular(() => {
      EVENTOS.forEach((e) => document.addEventListener(e, this.registrarActividad, OPCIONES));
      document.addEventListener('visibilitychange', this.alCambiarVisibilidad);
      this.programar(LIMITE_INACTIVIDAD_MS);
    });
  }

  /** Deja de vigilar (al cerrar sesión por cualquier motivo). */
  detener(): void {
    if (this.temporizador) {
      clearTimeout(this.temporizador);
      this.temporizador = null;
    }
    this.alExpirar = null;
    EVENTOS.forEach((e) => document.removeEventListener(e, this.registrarActividad, OPCIONES));
    document.removeEventListener('visibilitychange', this.alCambiarVisibilidad);
    sessionStorage.removeItem(CLAVE_ULTIMA_ACTIVIDAD);
  }

  /** True si la página se recargó cuando la última actividad ya superaba el límite. */
  vencioAntesDeRecargar(): boolean {
    const guardada = Number(sessionStorage.getItem(CLAVE_ULTIMA_ACTIVIDAD));
    return guardada > 0 && Date.now() - guardada >= LIMITE_INACTIVIDAD_MS;
  }

  private programar(ms: number): void {
    if (this.temporizador) {
      clearTimeout(this.temporizador);
    }
    this.temporizador = setTimeout(() => this.comprobar(), ms);
  }

  private comprobar(): void {
    if (!this.alExpirar) {
      return;
    }
    const restante = LIMITE_INACTIVIDAD_MS - (Date.now() - this.ultimaActividad);
    if (restante > 0) {
      this.programar(restante);
      return;
    }
    const alExpirar = this.alExpirar;
    this.detener();
    this.zona.run(alExpirar);
  }
}
