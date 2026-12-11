export type EstadoVehiculo = 'DISPONIBLE' | 'RESERVADO' | 'VENDIDO';
export type Origen = 'CONCESIONARIA' | 'IMPORTADORA' | 'CARGA_CSV';

/** Lo que el formulario envía a POST / PUT /api/v1/vehiculos (VehiculoDatos en el backend). */
export interface VehiculoRequest {
  vin: string;
  placa: string;
  marcaId: number;
  modelo: string;
  anio: number;
  color: string;
  kilometraje: number;
  precio: number;
  fechaIngreso: string;
  estado: '' | 'DISPONIBLE' | 'RESERVADO';
}

export interface VehiculoResponse {
  id: number;
  vin: string;
  placa: string | null;
  marcaId: number;
  marca: string;
  modelo: string;
  anio: number;
  color: string;
  kilometraje: number;
  precio: number;
  /** AAAA-MM-DD */
  fechaIngreso: string;
  estado: EstadoVehiculo;
  origen: Origen;
}

export interface FiltroVehiculos {
  buscar: string;
  marca: string;
  estado: string;
  pagina: number;
  tamano: number;
}

export interface PaginaVehiculos {
  vehiculos: VehiculoResponse[];
  total: number;
}
