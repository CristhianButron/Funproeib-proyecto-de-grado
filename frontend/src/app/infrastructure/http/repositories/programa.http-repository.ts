import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { NuevaEdicionRequest, ProgramaRequest, ProgramaResponse } from '../../../domain/models/programa.model';
import { UsuarioResponse } from '../../../domain/models/usuario.model';
import { ProgramaRepository } from '../../../domain/repositories/programa.repository';

@Injectable()
export class ProgramaHttpRepository extends ProgramaRepository {
  constructor(private api: ApiService) {
    super();
  }

  override listarTodos(): Observable<ProgramaResponse[]> {
    return this.api.get<ProgramaResponse[]>('/programas');
  }

  override obtenerPorId(id: number): Observable<ProgramaResponse> {
    return this.api.get<ProgramaResponse>(`/programas/${id}`);
  }

  override crear(request: ProgramaRequest): Observable<ProgramaResponse> {
    return this.api.post<ProgramaResponse>('/programas', request);
  }

  override crearNuevaEdicion(idOrigen: number, request: NuevaEdicionRequest): Observable<ProgramaResponse> {
    return this.api.post<ProgramaResponse>(`/programas/${idOrigen}/nueva-edicion`, request);
  }

  override actualizar(id: number, request: ProgramaRequest): Observable<ProgramaResponse> {
    return this.api.put<ProgramaResponse>(`/programas/${id}`, request);
  }

  override cambiarEstado(id: number, estado: string): Observable<ProgramaResponse> {
    return this.api.patch<ProgramaResponse>(`/programas/${id}/estado`, { estado });
  }

  // Quién ve/califica este programa; vacío es válido, significa que ningún evaluador está restringido a este (todos lo ven).
  override evaluadoresAsignados(idPrograma: number): Observable<UsuarioResponse[]> {
    return this.api.get<UsuarioResponse[]>(`/programas/${idPrograma}/evaluadores-asignados`);
  }

  override actualizarEvaluadoresAsignados(idPrograma: number, idsEvaluadores: number[]): Observable<void> {
    return this.api.patch<void>(`/programas/${idPrograma}/evaluadores-asignados`, { evaluadores: idsEvaluadores.map(String) });
  }
}
