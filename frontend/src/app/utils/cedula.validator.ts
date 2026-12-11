/**
 * Validación de cédulas de Ecuador (algoritmo módulo 10).
 *
 * Basado en el algoritmo de Víctor Díaz De La Gasca (Quito, 2013).
 * Es la misma regla que aplica el backend en CedulaEcuatorianaValidator.java
 * (registro de usuarios y cédula del comprador en VentaDatos).
 *
 * Devuelve null si la cédula es válida, o el mensaje de error si no lo es.
 */
export function validarCedula(cedulaEntrada: string | null | undefined): string | null {
  const cedula = (cedulaEntrada ?? '').trim();

  // 1. Debe tener 10 dígitos
  if (!/^\d{10}$/.test(cedula)) {
    return 'La cédula debe tener exactamente 10 dígitos numéricos.';
  }

  // 2. Los dos primeros dígitos son la región (Ecuador: 24 provincias)
  const region = parseInt(cedula.substring(0, 2), 10);
  if (region < 1 || region > 24) {
    return 'Esta cédula no pertenece a ninguna región (provincia 01 a 24).';
  }

  // 3. Último dígito (verificador)
  const ultimoDigito = parseInt(cedula.substring(9, 10), 10);

  // 4. Suma de los pares (posiciones 2, 4, 6 y 8)
  const pares =
    parseInt(cedula.substring(1, 2), 10) +
    parseInt(cedula.substring(3, 4), 10) +
    parseInt(cedula.substring(5, 6), 10) +
    parseInt(cedula.substring(7, 8), 10);

  // 5. Impares x 2; si el resultado es mayor a 9 se le resta 9
  let impares = 0;
  for (const i of [0, 2, 4, 6, 8]) {
    let n = parseInt(cedula.substring(i, i + 1), 10) * 2;
    if (n > 9) {
      n -= 9;
    }
    impares += n;
  }

  // 6-8. Decena inmediata superior menos la suma total
  const sumaTotal = pares + impares;
  const decena = (Math.floor(sumaTotal / 10) + 1) * 10;
  let digitoValidador = decena - sumaTotal;
  if (digitoValidador === 10) {
    digitoValidador = 0;
  }

  // 9. Comparar con el último dígito
  if (digitoValidador !== ultimoDigito) {
    return 'La cédula ingresada es incorrecta (el dígito verificador no coincide).';
  }
  return null;
}

/** true si la cédula es válida. */
export function esCedulaValida(cedula: string | null | undefined): boolean {
  return validarCedula(cedula) === null;
}
