export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegistroRequest extends LoginRequest {
  nombre: string;
  cedula: string;
}

export interface ValidacionCedulaResponse {
  valida: string;
  cedula: string;
  mensaje?: string;
}

export interface UsuarioSesion {
  username: string;
  nombre: string;
  rol: string;
}

/** Respuesta de login y registro: el JWT y el usuario. */
export interface SesionResponse {
  token: string;
  usuario: UsuarioSesion;
}
