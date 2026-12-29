import { Observable } from 'rxjs';
import { NuevaEdicionRequest, ProgramaRequest, ProgramaResponse } from '../models/programa.model';
import { UsuarioResponse } from '../models/usuario.model';

export abstract class ProgramaRepository {
  abstract listarTodos(): Observable<ProgramaResponse[]>;
  abstract obtenerPorId(id: number): Observable<ProgramaResponse>;
  abstract crear(request: ProgramaRequest): Observable<ProgramaResponse>;
  abstract crearNuevaEdicion(idOrigen: number, request: NuevaEdicionRequest): Observable<ProgramaResponse>;
  abstract actualizar(id: number, request: ProgramaRequest): Observable<ProgramaResponse>;
  abstract cambiarEstado(id: number, estado: string): Observable<ProgramaResponse>;
  // Quién ve/califica este programa; vacío es válido, significa que ningún evaluador está restringido a este (todos lo ven).
  abstract evaluadoresAsignados(idPrograma: number): Observable<UsuarioResponse[]>;
  abstract actualizarEvaluadoresAsignados(idPrograma: number, idsEvaluadores: number[]): Observable<void>;
}
