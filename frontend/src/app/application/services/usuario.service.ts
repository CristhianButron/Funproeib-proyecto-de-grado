import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { AdminCambiarPasswordRequest, CambiarPasswordObligatorioRequest, CambiarPasswordRequest, CorreccionPendiente, LecturaCarnet, LoginRequest, MedicionRevision, OlvidePasswordRequest, PageResponse, Permiso, ReenviarVerificacionRequest, RestablecerPasswordRequest, RolUsuario, UsuarioActualizarRequest, UsuarioCrearRequest, UsuarioEditarBasicoRequest, UsuarioRegistroRequest, UsuarioResponse } from '../../domain/models/usuario.model';
import { UsuarioRepository } from '../../domain/repositories/usuario.repository';

@Injectable({ providedIn: 'root' })
export class UsuarioService {
  constructor(private repositorio: UsuarioRepository) {}

  registrar(request: UsuarioRegistroRequest, carnetAnverso: File, carnetReverso: File): Observable<UsuarioResponse> {
    return this.repositorio.registrar(request, carnetAnverso, carnetReverso);
  }

  login(request: LoginRequest): Observable<UsuarioResponse> {
    return this.repositorio.login(request);
  }

  obtenerPorId(id: number): Observable<UsuarioResponse> {
    return this.repositorio.obtenerPorId(id);
  }

  actualizarPerfil(id: number, request: UsuarioActualizarRequest): Observable<UsuarioResponse> {
    return this.repositorio.actualizarPerfil(id, request);
  }

  listarTodos(): Observable<UsuarioResponse[]> {
    return this.repositorio.listarTodos();
  }

  listarPaginado(pagina: number, tamano: number, busqueda?: string, rol?: RolUsuario): Observable<PageResponse<UsuarioResponse>> {
    return this.repositorio.listarPaginado(pagina, tamano, busqueda, rol);
  }

  crear(request: UsuarioCrearRequest): Observable<UsuarioResponse> {
    return this.repositorio.crear(request);
  }

  editarDatosBasicos(id: number, request: UsuarioEditarBasicoRequest): Observable<UsuarioResponse> {
    return this.repositorio.editarDatosBasicos(id, request);
  }

  listarPendientesIdentidad(): Observable<UsuarioResponse[]> {
    return this.repositorio.listarPendientesIdentidad();
  }

  verificarCorreo(token: string): Observable<void> {
    return this.repositorio.verificarCorreo(token);
  }

  reenviarVerificacion(request: ReenviarVerificacionRequest): Observable<void> {
    return this.repositorio.reenviarVerificacion(request);
  }

  cambiarPassword(request: CambiarPasswordRequest): Observable<void> {
    return this.repositorio.cambiarPassword(request);
  }

  cambiarPasswordObligatorio(request: CambiarPasswordObligatorioRequest): Observable<void> {
    return this.repositorio.cambiarPasswordObligatorio(request);
  }

  olvidePassword(request: OlvidePasswordRequest): Observable<void> {
    return this.repositorio.olvidePassword(request);
  }

  restablecerPassword(request: RestablecerPasswordRequest): Observable<void> {
    return this.repositorio.restablecerPassword(request);
  }

  cambiarRol(id: number, rol: RolUsuario): Observable<UsuarioResponse> {
    return this.repositorio.cambiarRol(id, rol);
  }

  cambiarActivo(id: number, activo: boolean): Observable<UsuarioResponse> {
    return this.repositorio.cambiarActivo(id, activo);
  }

  actualizarPermisos(id: number, permisos: Permiso[]): Observable<UsuarioResponse> {
    return this.repositorio.actualizarPermisos(id, permisos);
  }

  cambiarPasswordAdmin(id: number, request: AdminCambiarPasswordRequest): Observable<void> {
    return this.repositorio.cambiarPasswordAdmin(id, request);
  }

  verificarIdentidad(id: number, medicion: MedicionRevision): Observable<UsuarioResponse> {
    return this.repositorio.verificarIdentidad(id, medicion);
  }

  rechazarIdentidad(id: number, medicion: MedicionRevision): Observable<void> {
    return this.repositorio.rechazarIdentidad(id, medicion);
  }

  pedirCorreccionCarnet(id: number, motivo: string, medicion: MedicionRevision): Observable<UsuarioResponse> {
    return this.repositorio.pedirCorreccionCarnet(id, motivo, medicion);
  }

  obtenerCorreccionCarnet(token: string): Observable<CorreccionPendiente> {
    return this.repositorio.obtenerCorreccionCarnet(token);
  }

  corregirCarnet(token: string, carnetAnverso: File, carnetReverso: File): Observable<void> {
    return this.repositorio.corregirCarnet(token, carnetAnverso, carnetReverso);
  }

  obtenerCarnet(id: number, lado: 'anverso' | 'reverso'): Observable<Blob> {
    return this.repositorio.obtenerCarnet(id, lado);
  }

  obtenerLecturaCarnet(id: number): Observable<LecturaCarnet> {
    return this.repositorio.obtenerLecturaCarnet(id);
  }

  volverALeerCarnet(id: number): Observable<LecturaCarnet> {
    return this.repositorio.volverALeerCarnet(id);
  }

  eliminar(id: number): Observable<void> {
    return this.repositorio.eliminar(id);
  }
}
