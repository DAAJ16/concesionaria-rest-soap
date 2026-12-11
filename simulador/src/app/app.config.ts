import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import localeEsEc from '@angular/common/locales/es-EC';
import { bitacoraInterceptor } from './soap/bitacora.interceptor';

registerLocaleData(localeEsEc);

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideHttpClient(withInterceptors([bitacoraInterceptor])),
    { provide: LOCALE_ID, useValue: 'es-EC' }
  ]
};
