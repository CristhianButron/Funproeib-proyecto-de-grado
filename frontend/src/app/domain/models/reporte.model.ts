import { EstadoAprovechamiento } from './postulacion.model';
import { TipoPrograma } from './programa.model';
import { Genero, NivelEducativo } from './usuario.model';

/** Null o ausente = sin filtrar. Siempre son beneficiarios de programas finalizados; las fechas acotan cuándo finalizaron. */
export interface FiltroReporte {
  tipoPrograma?: TipoPrograma | null;
  idPrograma?: number | null;
  genero?: Genero | null;
  nivelEducativo?: NivelEducativo | null;
  idPais?: number | null;
  idCiudad?: number | null;
  resultado?: EstadoAprovechamiento | null;
  fechaDesde?: string | null;
  fechaHasta?: string | null;
}

/** Con agrupaciones es un resumen con sus indicadores; sin ellas, una lista de personas con las columnas elegidas. */
export interface ConfiguracionReporte {
  filtro: FiltroReporte;
  columnas: string[];
  agrupaciones: string[];
  indicadores: string[];
}

export interface OpcionReporte {
  clave: string;
  titulo: string;
  /** Dato que identifica a la persona. */
  personal: boolean;
}

/** Lo que el servidor permite elegir a quien consulta. */
export interface OpcionesReporte {
  columnas: OpcionReporte[];
  agrupaciones: OpcionReporte[];
  indicadores: OpcionReporte[];
}

export type TipoCelda = 'TEXTO' | 'ENTERO' | 'DECIMAL' | 'PORCENTAJE' | 'FECHA';
export type ValorCelda = string | number | null;

export interface ColumnaReporte {
  clave: string;
  titulo: string;
  tipo: TipoCelda;
}

export interface TablaReporte {
  columnas: ColumnaReporte[];
  filas: ValorCelda[][];
  /** Solo en los resúmenes. */
  totales: ValorCelda[] | null;
  total: number;
}

export interface ReporteGuardadoRequest {
  nombre: string;
  compartido: boolean;
  configuracion: ConfiguracionReporte;
}

export interface ReporteGuardado extends ReporteGuardadoRequest {
  id: number;
  autor: string | null;
  puedeModificarse: boolean;
  actualizado: string;
}
