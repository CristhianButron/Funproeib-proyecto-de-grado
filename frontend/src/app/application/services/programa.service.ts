import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { NuevaEdicionRequest, ProgramaRequest, ProgramaResponse } from '../../domain/models/programa.model';
import { UsuarioResponse } from '../../domain/models/usuario.model';
import { ProgramaRepository } from '../../domain/repositories/programa.repository';

@Injectable({ providedIn: 'root' })
export class ProgramaService {
  constructor(private repositorio: ProgramaRepository) {}

  listarTodos(): Observable<ProgramaResponse[]> {
    return this.repositorio.listarTodos();
  }

  obtenerPorId(id: number): Observable<ProgramaResponse> {
    return this.repositorio.obtenerPorId(id);
  }

  crear(request: ProgramaRequest): Observable<ProgramaResponse> {
    return this.repositorio.crear(request);
  }

  crearNuevaEdicion(idOrigen: number, request: NuevaEdicionRequest): Observable<ProgramaResponse> {
    return this.repositorio.crearNuevaEdicion(idOrigen, request);
  }

  actualizar(id: number, request: ProgramaRequest): Observable<ProgramaResponse> {
    return this.repositorio.actualizar(id, request);
  }

  cambiarEstado(id: number, estado: string): Observable<ProgramaResponse> {
    return this.repositorio.cambiarEstado(id, estado);
  }

  evaluadoresAsignados(idPrograma: number): Observable<UsuarioResponse[]> {
    return this.repositorio.evaluadoresAsignados(idPrograma);
  }

  actualizarEvaluadoresAsignados(idPrograma: number, idsEvaluadores: number[]): Observable<void> {
    return this.repositorio.actualizarEvaluadoresAsignados(idPrograma, idsEvaluadores);
  }
}
