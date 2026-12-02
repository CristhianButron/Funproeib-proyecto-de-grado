import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import { AdminCambiarPasswordRequest, CambiarPasswordObligatorioRequest, CambiarPasswordRequest, LoginRequest, OlvidePasswordRequest, PageResponse, Permiso, ReenviarVerificacionRequest, RestablecerPasswordRequest, RolUsuario, UsuarioActualizarRequest, UsuarioCrearRequest, UsuarioEditarBasicoRequest, UsuarioRegistroRequest, UsuarioResponse } from '../models/usuario.model';

@Injectable({ providedIn: 'root' })
export class UsuarioService {
  constructor(private api: ApiService) {}

  registrar(request: UsuarioRegistroRequest, carnetAnverso: File, carnetReverso: File): Observable<UsuarioResponse> {
    const formData = new FormData();
    formData.append('datos', new Blob([JSON.stringify(request)], { type: 'application/json' }));
    formData.append('carnetAnverso', carnetAnverso);
    formData.append('carnetReverso', carnetReverso);
    return this.api.post<UsuarioResponse>('/usuarios/registro', formData);
  }

  login(request: LoginRequest): Observable<UsuarioResponse> {
    return this.api.post<UsuarioResponse>('/usuarios/login', request);
  }

  obtenerPorId(id: number): Observable<UsuarioResponse> {
    return this.api.get<UsuarioResponse>(`/usuarios/${id}`);
  }

  actualizarPerfil(id: number, request: UsuarioActualizarRequest): Observable<UsuarioResponse> {
    return this.api.put<UsuarioResponse>(`/usuarios/${id}`, request);
  }

  listarTodos(): Observable<UsuarioResponse[]> {
    return this.api.get<UsuarioResponse[]>('/usuarios');
  }

  // Distinta de listarTodos(): filtra y pagina en el backend en vez de traer
  // a todos los usuarios para filtrar en el navegador (ver UsuariosAdminComponent).
  listarPaginado(pagina: number, tamano: number, busqueda?: string, rol?: RolUsuario): Observable<PageResponse<UsuarioResponse>> {
    const query = new URLSearchParams({ pagina: String(pagina), tamano: String(tamano) });
    if (busqueda?.trim()) query.set('busqueda', busqueda.trim());
    if (rol) query.set('rol', rol);
    return this.api.get<PageResponse<UsuarioResponse>>(`/usuarios/pagina?${query.toString()}`);
  }

  // Distinto de registrar(): esto es para que un ADMIN cree una cuenta de
  // staff (o cualquier rol) directamente, sin el flujo de carnet/verificación.
  crear(request: UsuarioCrearRequest): Observable<UsuarioResponse> {
    return this.api.post<UsuarioResponse>('/usuarios', request);
  }

  editarDatosBasicos(id: number, request: UsuarioEditarBasicoRequest): Observable<UsuarioResponse> {
    return this.api.patchBody<UsuarioResponse>(`/usuarios/${id}/datos-basicos`, request);
  }

  listarPendientesIdentidad(): Observable<UsuarioResponse[]> {
    return this.api.get<UsuarioResponse[]>('/usuarios/pendientes-identidad');
  }

  verificarCorreo(token: string): Observable<void> {
    return this.api.get<void>(`/usuarios/verificar-correo?token=${encodeURIComponent(token)}`);
  }

  reenviarVerificacion(request: ReenviarVerificacionRequest): Observable<void> {
    return this.api.post<void>('/usuarios/reenviar-verificacion', request);
  }

  cambiarPassword(request: CambiarPasswordRequest): Observable<void> {
    return this.api.post<void>('/usuarios/cambiar-password', request);
  }

  cambiarPasswordObligatorio(request: CambiarPasswordObligatorioRequest): Observable<void> {
    return this.api.post<void>('/usuarios/cambiar-password-obligatorio', request);
  }

  olvidePassword(request: OlvidePasswordRequest): Observable<void> {
    return this.api.post<void>('/usuarios/olvide-password', request);
  }

  restablecerPassword(request: RestablecerPasswordRequest): Observable<void> {
    return this.api.post<void>('/usuarios/restablecer-password', request);
  }

  cambiarRol(id: number, rol: RolUsuario): Observable<UsuarioResponse> {
    return this.api.patch<UsuarioResponse>(`/usuarios/${id}/rol`, { rol });
  }

  cambiarActivo(id: number, activo: boolean): Observable<UsuarioResponse> {
    return this.api.patch<UsuarioResponse>(`/usuarios/${id}/activo`, { activo: String(activo) });
  }

  // Solo tiene efecto en una cuenta EVALUADOR (ver UsuarioServiceImpl en el
  // backend). Dejar el array vacío (desmarcar todo) no deja al evaluador sin
  // ningún acceso: el backend interpreta "ningún permiso guardado" como
  // "usar los permisos por defecto" (ver permisosEfectivos). Para quitarle
  // todo el acceso a alguien, desactiva la cuenta en vez de vaciar sus
  // permisos.
  actualizarPermisos(id: number, permisos: Permiso[]): Observable<UsuarioResponse> {
    return this.api.patch<UsuarioResponse>(`/usuarios/${id}/permisos`, { permisos });
  }

  // Igual que actualizarPermisos, pero para restringir a un evaluador a
  // solo ciertos programas. Vacío = sin restricción, ve todos.
  actualizarProgramasAsignados(id: number, programas: number[]): Observable<UsuarioResponse> {
    return this.api.patch<UsuarioResponse>(`/usuarios/${id}/programas-asignados`, { programas: programas.map(String) });
  }

  // Solo ADMIN, y solo contra EVALUADOR/POSTULANTE (el backend rechaza otro
  // ADMIN). No pide la contraseña actual: pensado para cuando la persona la
  // olvidó.
  cambiarPasswordAdmin(id: number, request: AdminCambiarPasswordRequest): Observable<void> {
    return this.api.patchBody<void>(`/usuarios/${id}/contrasena`, request);
  }

  verificarIdentidad(id: number): Observable<UsuarioResponse> {
    return this.api.patch<UsuarioResponse>(`/usuarios/${id}/identidad/verificar`);
  }

  // Elimina la cuenta completa del postulante (ver UsuarioServiceImpl en el
  // backend): la cuenta deja de existir, no queda en ningún estado "rechazada".
  rechazarIdentidad(id: number): Observable<void> {
    return this.api.patch<void>(`/usuarios/${id}/identidad/rechazar`);
  }

  obtenerCarnet(id: number, lado: 'anverso' | 'reverso'): Observable<Blob> {
    return this.api.getBlob(`/usuarios/${id}/carnet/${lado}`);
  }

  // Distinta de rechazarIdentidad: esta es una baja administrativa normal
  // (sin correo de aviso), para cuentas que ya no corresponde que existan.
  eliminar(id: number): Observable<void> {
    return this.api.delete<void>(`/usuarios/${id}`);
  }
}
