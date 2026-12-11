/** Lo que se envía a POST /api/v1/ventas. El vendedor sale del JWT. */
export interface VentaRequest {
  vehiculoId: number;
  compradorCedula: string;
  compradorNombre: string;
  fechaVenta: string;
  precioFinal: number;
}

export interface VentaResponse {
  id: number;
  vehiculoId: number;
  vin: string;
  /** Marca, modelo y año */
  vehiculo: string;
  vendedor: string;
  compradorCedula: string;
  compradorNombre: string;
  fechaVenta: string;
  precioFinal: number;
}

export interface PaginaVentas {
  ventas: VentaResponse[];
  total: number;
}
