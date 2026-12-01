// PDF, WORD y PNG son los tres formatos de archivo que un requisito puede
// pedir (uno solo por requisito); ENLACE no es un archivo, es una URL.
export type TipoDocumento = 'PDF' | 'WORD' | 'PNG' | 'ENLACE';

export interface ReqDocumentoRequest {
  idPrograma: number;
  nombreDocumento: string;
  descripcion?: string;
  obligatorio: boolean;
  tipoPermitido: TipoDocumento;
}

export interface ReqDocumentoResponse {
  id: number;
  idPrograma: number;
  nombrePrograma: string;
  nombreDocumento: string;
  descripcion?: string;
  obligatorio: boolean;
  tipoPermitido: TipoDocumento;
}

export interface DocumentoRequest {
  idPostulacion: number;
  idReqDocumento: number;
  rutaArchivo: string;
  tipo: TipoDocumento;
}

export interface DocumentoResponse {
  id: number;
  idPostulacion: number;
  idReqDocumento: number;
  nombreReqDocumento: string;
  rutaArchivo: string;
  // Nombre original del archivo (sin el UUID interno); viene undefined para
  // documentos de tipo ENLACE. Sirve para forzar la descarga con ese nombre.
  nombreArchivo?: string;
  tipo: TipoDocumento;
  fechaCarga: string;
  verificado: boolean;
}
