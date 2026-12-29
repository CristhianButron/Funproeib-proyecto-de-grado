import { EstadoPostulacion } from './postulacion.model';

export type EstadoDocumento = 'PENDIENTE' | 'OBSERVADO' | 'APROBADO';

// Un formato por requisito; ENLACE no es un archivo, es una URL.
export type TipoDocumento = 'PDF' | 'WORD' | 'PNG' | 'ENLACE';

export type CategoriaDocumento = 'IDENTIDAD' | 'ACADEMICO' | 'LABORAL' | 'RESPALDO_INSTITUCIONAL' | 'OTRO';

export type AccionDocumento = 'CONSULTA' | 'DESCARGA';

export interface DatosDocumento {
  emisor: string | null;
  /** AAAA-MM-DD */
  fechaEmision: string | null;
}

export interface ReqDocumentoRequest {
  idPrograma: number;
  nombreDocumento: string;
  descripcion?: string;
  obligatorio: boolean;
  tipoPermitido: TipoDocumento;
  /** Null = sin clasificar. */
  categoria: CategoriaDocumento | null;
}

export interface ReqDocumentoResponse {
  id: number;
  idPrograma: number;
  nombrePrograma: string;
  nombreDocumento: string;
  descripcion?: string;
  obligatorio: boolean;
  tipoPermitido: TipoDocumento;
  /** Null = sin clasificar. */
  categoria: CategoriaDocumento | null;
}

export interface DocumentoRequest {
  idPostulacion: number;
  idReqDocumento: number;
  rutaArchivo: string;
  tipo: TipoDocumento;
  emisor: string | null;
  fechaEmision: string | null;
}

export interface DocumentoResponse {
  id: number;
  idPostulacion: number;
  idReqDocumento: number;
  nombreReqDocumento: string;
  categoria: CategoriaDocumento | null;
  rutaArchivo: string;
  // Nombre original (sin el UUID interno); undefined para ENLACE. Sirve para forzar la descarga con ese nombre.
  nombreArchivo?: string;
  tipo: TipoDocumento;
  fechaCarga: string;
  estado: EstadoDocumento;
  /** Lo que se pidió corregir; solo mientras está OBSERVADO. */
  motivo: string | null;
  puedeQuitarse: boolean;
  /** De la primera a la actual; nunca vacío. */
  versiones: DocumentoVersion[];
}

export interface DocumentoVersion {
  numero: number;
  tipo: TipoDocumento;
  enlace: string | null;
  nombreArchivo: string | null;
  emisor: string | null;
  fechaEmision: string | null;
  fechaCarga: string;
  /** Null si se subió antes de que se registrara el autor. */
  nombreAutor: string | null;
  estado: EstadoDocumento;
  motivo: string | null;
  /** Null también cuando consulta el propio postulante. */
  nombreRevisor: string | null;
  fechaRevision: string | null;
}

export interface FiltroDocumentos {
  /** Postulante, CI, nombre del documento o emisor. */
  texto?: string;
  idPrograma?: number;
  categoria?: CategoriaDocumento;
  formato?: TipoDocumento;
  estado?: EstadoDocumento;
  /** Fechas de carga, ambas incluidas. */
  fechaDesde?: string;
  fechaHasta?: string;
}

export interface DocumentoEncontrado {
  id: number;
  nombreDocumento: string;
  categoria: CategoriaDocumento | null;
  tipo: TipoDocumento;
  nombreArchivo: string | null;
  enlace: string | null;
  emisor: string | null;
  fechaEmision: string | null;
  fechaCarga: string;
  /** La actual; también es cuántas se entregaron. */
  numeroVersion: number;
  estado: EstadoDocumento;
  idPostulacion: number;
  idUsuario: number;
  nombrePostulante: string;
  ci: string;
  nombrePrograma: string;
  edicion: string | null;
}

export interface AccesoDocumento {
  numeroVersion: number;
  accion: AccionDocumento;
  nombreUsuario: string | null;
  fecha: string;
}

export interface ExpedienteResponse {
  idUsuario: number;
  nombreCompleto: string;
  ci: string;
  postulaciones: {
    idPostulacion: number;
    nombrePrograma: string;
    edicion: string | null;
    fechaPostulacion: string;
    estado: EstadoPostulacion;
    documentos: DocumentoResponse[];
  }[];
}
