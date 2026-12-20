export type EstadoPostulacion = 'INCOMPLETA' | 'PENDIENTE' | 'EVALUADA' | 'ACEPTADA' | 'RECHAZADA' | 'BLOQUEADA';
export type EstadoAprovechamiento = 'PENDIENTE' | 'APROBADO' | 'REPROBADO' | 'ABANDONO';

export interface CambioEstadoResponse {
  /** Null en la primera fila: la creación de la postulación. */
  estadoAnterior: EstadoPostulacion | null;
  estadoNuevo: EstadoPostulacion;
  /** Null si el cambio lo hizo el sistema. */
  nombreUsuario: string | null;
  motivo: string | null;
  fecha: string;
}

export interface PostulacionRequest {
  idUsuario: number;
  idPrograma: number;
}

export interface PostulacionResponse {
  id: number;
  idUsuario: number;
  nombrePostulante: string;
  idPrograma: number;
  nombrePrograma: string;
  fechaPostulacion: string;
  estado: EstadoPostulacion;
  /** Estados a los que se puede pasar a mano desde el actual: la regla la decide el backend. */
  decisionesPosibles: EstadoPostulacion[];
  estadoAprovechamiento: EstadoAprovechamiento;
}
