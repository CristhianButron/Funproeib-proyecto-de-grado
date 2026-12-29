export type TipoPrograma = 'DIPLOMADO' | 'CURSO' | 'TALLER';
export type EstadoPrograma = 'BORRADOR' | 'ACTIVO' | 'ABIERTO' | 'CERRADO';

export interface ProgramaRequest {
  nombre: string;
  tipo: TipoPrograma;
  edicion?: string;
  fechaInicio: string;
  fechaFin: string;
  cuposDisponibles: number;
  descripcion?: string;
  modulos?: string[];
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
  modulos: string[];
  /** Programa del que se copió esta edición, si no se creó desde cero. */
  idProgramaOrigen?: number | null;
  edicionOrigen?: string | null;
  totalPostulantes: number;
  totalBeneficiarios: number;
}
