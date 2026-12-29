import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { AvanceModuloRequest, ParticipacionResponse, SeguimientoResponse } from '../../../domain/models/seguimiento.model';
import { SeguimientoRepository } from '../../../domain/repositories/seguimiento.repository';

@Injectable()
export class SeguimientoHttpRepository extends SeguimientoRepository {
  constructor(private api: ApiService) {
    super();
  }

  override obtener(idPostulacion: number): Observable<SeguimientoResponse> {
    return this.api.get<SeguimientoResponse>(`/seguimiento/postulacion/${idPostulacion}`);
  }

  override registrar(idPostulacion: number, idModulo: number, request: AvanceModuloRequest): Observable<SeguimientoResponse> {
    return this.api.put<SeguimientoResponse>(`/seguimiento/postulacion/${idPostulacion}/modulo/${idModulo}`, request);
  }

  override listarPorPrograma(idPrograma: number): Observable<ParticipacionResponse[]> {
    return this.api.get<ParticipacionResponse[]>(`/seguimiento/programa/${idPrograma}`);
  }

  override listarPorUsuario(idUsuario: number): Observable<ParticipacionResponse[]> {
    return this.api.get<ParticipacionResponse[]>(`/seguimiento/usuario/${idUsuario}`);
  }
}
