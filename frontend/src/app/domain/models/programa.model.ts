export type TipoPrograma = 'DIPLOMADO' | 'CURSO' | 'TALLER';
export type EstadoPrograma = 'BORRADOR' | 'ACTIVO' | 'ABIERTO' | 'CERRADO';

/** Sin id es un módulo nuevo; con id se conserva el avance registrado aunque cambie de nombre o de lugar. */
export interface Modulo {
  id?: number;
  nombre: string;
}

export interface ProgramaRequest {
  nombre: string;
  tipo: TipoPrograma;
  edicion?: string;
  fechaInicio: string;
  fechaFin: string;
  cuposDisponibles: number;
  descripcion?: string;
  modulos?: Modulo[];
}

/** Lo que se pide al copiar un programa; el resto se toma del original. */
export interface NuevaEdicionRequest {
  edicion: string;
  fechaInicio: string;
  fechaFin: string;
  cuposDisponibles: number;
}

export interface ProgramaResponse {
  id: number;
  nombre: string;
  tipo: TipoPrograma;
  edicion?: string;
  fechaInicio: string;
  fechaFin: string;
  cuposDisponibles: number;
  estado: EstadoPrograma;
  descripcion?: string;
  modulos: Modulo[];
  /** Programa del que se copió esta edición, si no se creó desde cero. */
  idProgramaOrigen?: number | null;
  edicionOrigen?: string | null;
  totalPostulantes: number;
  totalBeneficiarios: number;
}
