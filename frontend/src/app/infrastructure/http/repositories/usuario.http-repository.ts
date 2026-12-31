import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { AdminCambiarPasswordRequest, CambiarPasswordObligatorioRequest, CambiarPasswordRequest, CorreccionPendiente, LecturaCarnet, LoginRequest, MedicionRevision, OlvidePasswordRequest, PageResponse, Permiso, ReenviarVerificacionRequest, RestablecerPasswordRequest, RolUsuario, UsuarioActualizarRequest, UsuarioCrearRequest, UsuarioEditarBasicoRequest, UsuarioRegistroRequest, UsuarioResponse } from '../../../domain/models/usuario.model';
import { UsuarioRepository } from '../../../domain/repositories/usuario.repository';

const parametros = (m: MedicionRevision) => ({ segundos: String(m.segundos), conOcr: String(m.conOcr) });

@Injectable()
export class UsuarioHttpRepository extends UsuarioRepository {
  constructor(private api: ApiService) {
    super();
  }

  override registrar(request: UsuarioRegistroRequest, carnetAnverso: File, carnetReverso: File): Observable<UsuarioResponse> {
    const formData = new FormData();
    formData.append('datos', new Blob([JSON.stringify(request)], { type: 'application/json' }));
    formData.append('carnetAnverso', carnetAnverso);
    formData.append('carnetReverso', carnetReverso);
    return this.api.post<UsuarioResponse>('/usuarios/registro', formData);
  }

  override login(request: LoginRequest): Observable<UsuarioResponse> {
    return this.api.post<UsuarioResponse>('/usuarios/login', request);
  }

  override obtenerPorId(id: number): Observable<UsuarioResponse> {
    return this.api.get<UsuarioResponse>(`/usuarios/${id}`);
  }

  override actualizarPerfil(id: number, request: UsuarioActualizarRequest): Observable<UsuarioResponse> {
    return this.api.put<UsuarioResponse>(`/usuarios/${id}`, request);
  }

  override listarTodos(): Observable<UsuarioResponse[]> {
    return this.api.get<UsuarioResponse[]>('/usuarios');
  }

  // Distinta de listarTodos(): filtra y pagina en el backend en vez de traer todo para filtrar en el navegador.
  override listarPaginado(pagina: number, tamano: number, busqueda?: string, rol?: RolUsuario): Observable<PageResponse<UsuarioResponse>> {
    const query = new URLSearchParams({ pagina: String(pagina), tamano: String(tamano) });
    if (busqueda?.trim()) query.set('busqueda', busqueda.trim());
    if (rol) query.set('rol', rol);
    return this.api.get<PageResponse<UsuarioResponse>>(`/usuarios/pagina?${query.toString()}`);
  }

  // Distinto de registrar(): un ADMIN crea una cuenta de staff directamente, sin el flujo de carnet/verificación.
  override crear(request: UsuarioCrearRequest): Observable<UsuarioResponse> {
    return this.api.post<UsuarioResponse>('/usuarios', request);
  }

  override editarDatosBasicos(id: number, request: UsuarioEditarBasicoRequest): Observable<UsuarioResponse> {
    return this.api.patchBody<UsuarioResponse>(`/usuarios/${id}/datos-basicos`, request);
  }

  override listarPendientesIdentidad(): Observable<UsuarioResponse[]> {
    return this.api.get<UsuarioResponse[]>('/usuarios/pendientes-identidad');
  }

  override verificarCorreo(token: string): Observable<void> {
    return this.api.get<void>(`/usuarios/verificar-correo?token=${encodeURIComponent(token)}`);
  }

  override reenviarVerificacion(request: ReenviarVerificacionRequest): Observable<void> {
    return this.api.post<void>('/usuarios/reenviar-verificacion', request);
  }

  override cambiarPassword(request: CambiarPasswordRequest): Observable<void> {
    return this.api.post<void>('/usuarios/cambiar-password', request);
  }

  override cambiarPasswordObligatorio(request: CambiarPasswordObligatorioRequest): Observable<void> {
    return this.api.post<void>('/usuarios/cambiar-password-obligatorio', request);
  }

  override olvidePassword(request: OlvidePasswordRequest): Observable<void> {
    return this.api.post<void>('/usuarios/olvide-password', request);
  }

  override restablecerPassword(request: RestablecerPasswordRequest): Observable<void> {
    return this.api.post<void>('/usuarios/restablecer-password', request);
  }

  override cambiarRol(id: number, rol: RolUsuario): Observable<UsuarioResponse> {
    return this.api.patch<UsuarioResponse>(`/usuarios/${id}/rol`, { rol });
  }

  override cambiarActivo(id: number, activo: boolean): Observable<UsuarioResponse> {
    return this.api.patch<UsuarioResponse>(`/usuarios/${id}/activo`, { activo: String(activo) });
  }

  // Solo en EVALUADOR; array vacío no deja sin acceso, el backend lo interpreta como "usar permisos por defecto" (permisosEfectivos).
  override actualizarPermisos(id: number, permisos: Permiso[]): Observable<UsuarioResponse> {
    return this.api.patch<UsuarioResponse>(`/usuarios/${id}/permisos`, { permisos });
  }

  // Solo ADMIN contra EVALUADOR/POSTULANTE (el backend rechaza otro ADMIN); no pide la contraseña actual.
  override cambiarPasswordAdmin(id: number, request: AdminCambiarPasswordRequest): Observable<void> {
    return this.api.patchBody<void>(`/usuarios/${id}/contrasena`, request);
  }

  override verificarIdentidad(id: number, medicion: MedicionRevision): Observable<UsuarioResponse> {
    return this.api.patch<UsuarioResponse>(`/usuarios/${id}/identidad/verificar`, parametros(medicion));
  }

  // Elimina la cuenta completa del postulante: no queda en ningún estado "rechazada".
  override rechazarIdentidad(id: number, medicion: MedicionRevision): Observable<void> {
    return this.api.patch<void>(`/usuarios/${id}/identidad/rechazar`, parametros(medicion));
  }

  override pedirCorreccionCarnet(id: number, motivo: string, medicion: MedicionRevision): Observable<UsuarioResponse> {
    return this.api.patchBody<UsuarioResponse>(`/usuarios/${id}/identidad/correccion`, { motivo, ...medicion });
  }

  override obtenerCorreccionCarnet(token: string): Observable<CorreccionPendiente> {
    return this.api.get<CorreccionPendiente>(`/usuarios/corregir-carnet?token=${encodeURIComponent(token)}`);
  }

  override corregirCarnet(token: string, carnetAnverso: File, carnetReverso: File): Observable<void> {
    const formData = new FormData();
    formData.append('token', token);
    formData.append('carnetAnverso', carnetAnverso);
    formData.append('carnetReverso', carnetReverso);
    return this.api.post<void>('/usuarios/corregir-carnet', formData);
  }

  override obtenerCarnet(id: number, lado: 'anverso' | 'reverso'): Observable<Blob> {
    return this.api.getBlob(`/usuarios/${id}/carnet/${lado}`);
  }

  override obtenerLecturaCarnet(id: number): Observable<LecturaCarnet> {
    return this.api.get<LecturaCarnet>(`/usuarios/${id}/carnet/lectura`);
  }

  override volverALeerCarnet(id: number): Observable<LecturaCarnet> {
    return this.api.post<LecturaCarnet>(`/usuarios/${id}/carnet/lectura`, {});
  }

  // Distinta de rechazarIdentidad: baja administrativa normal (sin correo de aviso).
  override eliminar(id: number): Observable<void> {
    return this.api.delete<void>(`/usuarios/${id}`);
  }
}
