import { EstadoAprovechamiento } from './postulacion.model';
import { TipoPrograma } from './programa.model';

/** SIN_INFORMACION: nadie registró nada todavía. No equivale a reprobado. */
export type EstadoModulo = 'SIN_INFORMACION' | 'EN_CURSO' | 'APROBADO' | 'REPROBADO';

export interface ResumenAvance {
  total: number;
  aprobados: number;
  reprobados: number;
  enCurso: number;
  sinInformacion: number;
  /** Módulos aprobados sobre el total; null si el programa no tiene módulos. */
  porcentaje: number | null;
}

export interface AvanceModuloRequest {
  estado: EstadoModulo;
  nota: number | null;
  evidencia: string | null;
}

export interface AvanceModuloResponse extends AvanceModuloRequest {
  idModulo: number;
  nombre: string;
  responsable: string | null;
  fecha: string | null;
}

export interface SeguimientoResponse {
  resumen: ResumenAvance;
  modulos: AvanceModuloResponse[];
}

/** Lo que ve la propia persona de un programa suyo: sin notas ni evidencias. */
export interface MiPrograma {
  idPostulacion: number;
  nombrePrograma: string;
  tipo: TipoPrograma;
  edicion: string | null;
  fechaInicio: string;
  fechaFin: string;
  finalizado: boolean;
  resultado: EstadoAprovechamiento;
  avance: ResumenAvance;
  modulos: { nombre: string; estado: EstadoModulo }[];
}

/** Un programa en el que la persona fue aceptada. */
export interface ParticipacionResponse {
  idPostulacion: number;
  idUsuario: number;
  nombrePrograma: string;
  tipo: TipoPrograma;
  edicion: string | null;
  fechaInicio: string;
  fechaFin: string;
  estadoAprovechamiento: EstadoAprovechamiento;
  resumen: ResumenAvance;
}
