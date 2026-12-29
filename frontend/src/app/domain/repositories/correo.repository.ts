import { Observable } from 'rxjs';
import { CorreoResponse, EstadoCorreo, ResumenCorreos } from '../models/correo.model';
import { PageResponse } from '../models/usuario.model';

export abstract class CorreoRepository {
  abstract listar(pagina: number, tamano: number, estado?: EstadoCorreo): Observable<PageResponse<CorreoResponse>>;
  abstract resumen(): Observable<ResumenCorreos>;
  abstract reintentar(id: number): Observable<CorreoResponse>;
}
