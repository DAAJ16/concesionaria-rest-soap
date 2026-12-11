import { HttpErrorResponse, HttpHeaders } from '@angular/common/http';

/**
 * Utilidades para hablar SOAP 1.1 "a mano" con la concesionaria: se arma el sobre XML, se envía con
 * Content-Type text/xml a /ws y se lee la respuesta con DOMParser. Contrato: /ws/concesionaria.wsdl.
 */
export const NS = 'http://uio.edu/concesionaria/soap';
export const URL_SOAP = '/ws';
export const CABECERAS_SOAP = new HttpHeaders({ 'Content-Type': 'text/xml; charset=utf-8', SOAPAction: '' });

/** Sobre SOAP con un elemento kc:Xxx en el Body (kc = Kilómetro Cero). */
export function sobre(elemento: string, contenido: string): string {
  return '<?xml version="1.0" encoding="UTF-8"?>' +
    `<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:kc="${NS}">` +
    `<soapenv:Header/><soapenv:Body><kc:${elemento}>${contenido}</kc:${elemento}></soapenv:Body></soapenv:Envelope>`;
}

/** Busca el elemento de respuesta (p. ej. RegistrarVehiculoResponse) en el XML recibido. */
export function respuesta(xml: string, elemento: string): Element {
  const nodo = new DOMParser().parseFromString(xml, 'text/xml').getElementsByTagNameNS(NS, elemento)[0];
  if (!nodo) {
    throw new Error(`El servidor no devolvió ${elemento}.`);
  }
  return nodo;
}

/** Convierte un SOAP Fault (o un fallo de red) en HttpErrorResponse con { mensaje, tipoFault }. */
export function comoError(err: unknown): HttpErrorResponse {
  if (!(err instanceof HttpErrorResponse)) {
    return new HttpErrorResponse({ status: 500, error: { mensaje: err instanceof Error ? err.message : String(err) } });
  }
  let mensaje: string | undefined;
  let tipoFault: string | undefined;
  if (typeof err.error === 'string' && err.error.includes('Fault')) {
    const doc = new DOMParser().parseFromString(err.error, 'text/xml');
    mensaje = doc.getElementsByTagName('faultstring')[0]?.textContent?.trim();
    tipoFault = doc.getElementsByTagName('faultcode')[0]?.textContent?.trim();
  }
  if (!mensaje && err.status === 0) {
    mensaje = 'No hay conexión con la concesionaria. Comprueba que el backend esté encendido en el puerto 8080.';
  }
  return new HttpErrorResponse({
    status: err.status,
    statusText: err.statusText,
    url: err.url ?? undefined,
    error: mensaje ? { mensaje, tipoFault } : null
  });
}

export function mensajeDe(err: HttpErrorResponse, porDefecto: string): string {
  return (err.error as { mensaje?: string } | null)?.mensaje ?? `${porDefecto} (HTTP ${err.status})`;
}

export function escapar(valor: string): string {
  return valor.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

/** Lee el archivo y devuelve su contenido en Base64 (para xs:base64Binary). */
export function leerBase64(archivo: File): Promise<string> {
  return new Promise((resolver, rechazar) => {
    const lector = new FileReader();
    lector.onload = () => {
      const url = String(lector.result);
      resolver(url.slice(url.indexOf(',') + 1));
    };
    lector.onerror = () => rechazar(new Error(`No se pudo leer «${archivo.name}».`));
    lector.readAsDataURL(archivo);
  });
}

export function hijos(el: Element, nombre: string): Element[] {
  return Array.from(el.children).filter((c) => c.localName === nombre);
}

export function primero(el: Element, nombre: string): Element {
  const hijo = hijos(el, nombre)[0];
  if (!hijo) {
    throw new Error(`La respuesta SOAP no trae ${nombre}.`);
  }
  return hijo;
}

export function texto(el: Element, nombre: string): string {
  return hijos(el, nombre)[0]?.textContent ?? '';
}

export function numero(el: Element, nombre: string): number {
  return Number(texto(el, nombre) || 0);
}
