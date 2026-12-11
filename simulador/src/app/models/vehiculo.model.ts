/** Vehículo tal como lo devuelve la concesionaria por SOAP (tipo Vehiculo del WSDL). */
export interface VehiculoConcesionaria {
  id: number;
  vin: string;
  placa: string;
  marca: string;
  modelo: string;
  anio: number;
  color: string;
  kilometraje: number;
  precio: number;
  fechaIngreso: string;
  estado: string;
  origen: string;
}

/** Datos que la importadora envía en RegistrarVehiculo (tipo VehiculoEntrada). Todo viaja como texto. */
export interface VehiculoEntrada {
  vin: string;
  placa: string;
  marca: string;
  modelo: string;
  anio: string;
  color: string;
  kilometraje: string;
  precio: string;
  fechaIngreso: string;
}

/** Catálogo de marcas (ListarMarcas). */
export interface MarcaConcesionaria {
  id: number;
  nombre: string;
  paisOrigen: string;
}
