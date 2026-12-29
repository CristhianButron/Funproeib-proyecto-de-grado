import { Observable } from 'rxjs';
import {
  AccesoDocumento, AccionDocumento, DatosDocumento, DocumentoEncontrado, DocumentoRequest, DocumentoResponse, ExpedienteResponse, FiltroDocumentos, ReqDocumentoResponse,
} from '../models/documento.model';
import { PageResponse } from '../models/usuario.model';

export abstract class DocumentoRepository {
  abstract listarRequisitos(idPrograma: number): Observable<ReqDocumentoResponse[]>;
  abstract listarPorPostulacion(idPostulacion: number): Observable<DocumentoResponse[]>;
  abstract registrar(request: DocumentoRequest): Observable<DocumentoResponse>;
  abstract subirArchivo(idPostulacion: number, idReqDocumento: number, archivo: File, datos: DatosDocumento): Observable<DocumentoResponse>;
  abstract buscar(filtro: FiltroDocumentos, pagina: number, tamano: number): Observable<PageResponse<DocumentoEncontrado>>;
  /** El servidor registra quién lo pidió y para qué. numero undefined = la versión actual. */
  abstract obtenerArchivo(idDocumento: number, accion: AccionDocumento, numero?: number): Observable<Blob>;
  /** Un enlace se abre fuera del sistema: hay que avisar antes de abrirlo para que quede registrado. */
  abstract registrarConsultaDeEnlace(idDocumento: number, numero?: number): Observable<void>;
  abstract listarAccesos(idDocumento: number): Observable<AccesoDocumento[]>;
  abstract actualizarDatos(idDocumento: number, datos: DatosDocumento): Observable<DocumentoResponse>;
  abstract obtenerExpediente(idUsuario: number): Observable<ExpedienteResponse>;
  abstract aprobar(idDocumento: number): Observable<DocumentoResponse>;
  abstract observar(idDocumento: number, motivo: string): Observable<DocumentoResponse>;
  abstract eliminar(idDocumento: number): Observable<void>;
}
