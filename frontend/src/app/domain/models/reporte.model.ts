import { TipoPrograma } from './programa.model';
import { Genero, NivelEducativo } from './usuario.model';
import { EstadoAprovechamiento } from './postulacion.model';

// No incluye "estado": el reporte siempre son ACEPTADAS en programas finalizados; fechaDesde/Hasta acotan esa fecha de fin.
export interface ReporteFiltro {
  tipoPrograma?: TipoPrograma | null;
  idPrograma?: number | null;
  genero?: Genero | null;
  nivelEducativo?: NivelEducativo | null;
  idPais?: number | null;
  idCiudad?: number | null;
  fechaDesde?: string | null;
  fechaHasta?: string | null;
}

export interface BeneficiarioReporte {
  idPostulacion: number;
  idUsuario: number;
  nombreCompleto: string;
  ci: string;
  correo: string;
  telefono?: string;
  genero: Genero;
  edad?: number;
  fechaNacimiento?: string;
  nivelEducativo: NivelEducativo;
  autoidentificacionEtnica?: string;
  pais?: string;
  ciudad?: string;
  idPrograma: number;
  nombrePrograma: string;
  tipoPrograma: TipoPrograma;
  edicion?: string;
  fechaPostulacion: string;
  fechaFinPrograma: string;
  estadoAprovechamiento: EstadoAprovechamiento;
}
