import { Observable } from 'rxjs';
import { ReqDocumentoRequest, ReqDocumentoResponse } from '../models/documento.model';

export abstract class ReqDocumentoRepository {
  abstract listarPorPrograma(idPrograma: number): Observable<ReqDocumentoResponse[]>;
  abstract crear(request: ReqDocumentoRequest): Observable<ReqDocumentoResponse>;
  abstract actualizar(id: number, request: ReqDocumentoRequest): Observable<ReqDocumentoResponse>;
  // El backend rechaza esto si el requisito ya tiene documentos subidos; en ese caso solo queda editarlo.
  abstract eliminar(id: number): Observable<void>;
}
