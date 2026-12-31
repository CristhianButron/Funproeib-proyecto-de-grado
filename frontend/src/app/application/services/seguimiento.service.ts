import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { AvanceModuloRequest, MiPrograma, ParticipacionResponse, SeguimientoResponse } from '../../domain/models/seguimiento.model';
import { SeguimientoRepository } from '../../domain/repositories/seguimiento.repository';

@Injectable({ providedIn: 'root' })
export class SeguimientoService {
  constructor(private repositorio: SeguimientoRepository) {}

  obtener(idPostulacion: number): Observable<SeguimientoResponse> {
    return this.repositorio.obtener(idPostulacion);
  }

  registrar(idPostulacion: number, idModulo: number, request: AvanceModuloRequest): Observable<SeguimientoResponse> {
    return this.repositorio.registrar(idPostulacion, idModulo, request);
  }

  listarPorPrograma(idPrograma: number): Observable<ParticipacionResponse[]> {
    return this.repositorio.listarPorPrograma(idPrograma);
  }

  misProgramas(): Observable<MiPrograma[]> {
    return this.repositorio.misProgramas();
  }

  listarPorUsuario(idUsuario: number): Observable<ParticipacionResponse[]> {
    return this.repositorio.listarPorUsuario(idUsuario);
  }
}
