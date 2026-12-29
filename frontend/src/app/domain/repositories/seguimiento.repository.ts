import { Observable } from 'rxjs';
import { AvanceModuloRequest, ParticipacionResponse, SeguimientoResponse } from '../models/seguimiento.model';

export abstract class SeguimientoRepository {
  abstract obtener(idPostulacion: number): Observable<SeguimientoResponse>;
  abstract registrar(idPostulacion: number, idModulo: number, request: AvanceModuloRequest): Observable<SeguimientoResponse>;
  abstract listarPorPrograma(idPrograma: number): Observable<ParticipacionResponse[]>;
  abstract listarPorUsuario(idUsuario: number): Observable<ParticipacionResponse[]>;
}
