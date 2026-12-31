import { Observable } from 'rxjs';
import { AdminCambiarPasswordRequest, CambiarPasswordObligatorioRequest, CambiarPasswordRequest, CorreccionPendiente, LecturaCarnet, LoginRequest, MedicionRevision, OlvidePasswordRequest, PageResponse, Permiso, ReenviarVerificacionRequest, RestablecerPasswordRequest, RolUsuario, UsuarioActualizarRequest, UsuarioCrearRequest, UsuarioEditarBasicoRequest, UsuarioRegistroRequest, UsuarioResponse } from '../models/usuario.model';

export abstract class UsuarioRepository {
  abstract registrar(request: UsuarioRegistroRequest, carnetAnverso: File, carnetReverso: File): Observable<UsuarioResponse>;
  abstract login(request: LoginRequest): Observable<UsuarioResponse>;
  abstract obtenerPorId(id: number): Observable<UsuarioResponse>;
  abstract actualizarPerfil(id: number, request: UsuarioActualizarRequest): Observable<UsuarioResponse>;
  abstract listarTodos(): Observable<UsuarioResponse[]>;
  // Distinta de listarTodos(): filtra y pagina en el backend en vez de traer todo para filtrar en el navegador.
  abstract listarPaginado(pagina: number, tamano: number, busqueda?: string, rol?: RolUsuario): Observable<PageResponse<UsuarioResponse>>;
  // Distinto de registrar(): un ADMIN crea una cuenta de staff directamente, sin el flujo de carnet/verificación.
  abstract crear(request: UsuarioCrearRequest): Observable<UsuarioResponse>;
  abstract editarDatosBasicos(id: number, request: UsuarioEditarBasicoRequest): Observable<UsuarioResponse>;
  abstract listarPendientesIdentidad(): Observable<UsuarioResponse[]>;
  abstract verificarCorreo(token: string): Observable<void>;
  abstract reenviarVerificacion(request: ReenviarVerificacionRequest): Observable<void>;
  abstract cambiarPassword(request: CambiarPasswordRequest): Observable<void>;
  abstract cambiarPasswordObligatorio(request: CambiarPasswordObligatorioRequest): Observable<void>;
  abstract olvidePassword(request: OlvidePasswordRequest): Observable<void>;
  abstract restablecerPassword(request: RestablecerPasswordRequest): Observable<void>;
  abstract cambiarRol(id: number, rol: RolUsuario): Observable<UsuarioResponse>;
  abstract cambiarActivo(id: number, activo: boolean): Observable<UsuarioResponse>;
  // Solo en EVALUADOR; array vacío no deja sin acceso, el backend lo interpreta como "usar permisos por defecto" (permisosEfectivos).
  abstract actualizarPermisos(id: number, permisos: Permiso[]): Observable<UsuarioResponse>;
  // Solo ADMIN contra EVALUADOR/POSTULANTE (el backend rechaza otro ADMIN); no pide la contraseña actual.
  abstract cambiarPasswordAdmin(id: number, request: AdminCambiarPasswordRequest): Observable<void>;
  abstract verificarIdentidad(id: number, medicion: MedicionRevision): Observable<UsuarioResponse>;
  // Elimina la cuenta completa del postulante: no queda en ningún estado "rechazada".
  abstract rechazarIdentidad(id: number, medicion: MedicionRevision): Observable<void>;
  // Pide fotos nuevas del carnet por correo; la cuenta y sus datos se conservan.
  abstract pedirCorreccionCarnet(id: number, motivo: string, medicion: MedicionRevision): Observable<UsuarioResponse>;
  abstract obtenerCorreccionCarnet(token: string): Observable<CorreccionPendiente>;
  abstract corregirCarnet(token: string, carnetAnverso: File, carnetReverso: File): Observable<void>;
  abstract obtenerCarnet(id: number, lado: 'anverso' | 'reverso'): Observable<Blob>;
  abstract obtenerLecturaCarnet(id: number): Observable<LecturaCarnet>;
  abstract volverALeerCarnet(id: number): Observable<LecturaCarnet>;
  // Distinta de rechazarIdentidad: baja administrativa normal (sin correo de aviso).
  abstract eliminar(id: number): Observable<void>;
}
