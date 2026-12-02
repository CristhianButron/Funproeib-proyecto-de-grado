export type RolUsuario = 'POSTULANTE' | 'ADMIN' | 'EVALUADOR';
export type Genero = 'MASCULINO' | 'FEMENINO' | 'OTRO' | 'PREFIERO_NO_INDICAR';
export type NivelEducativo = 'SECUNDARIA' | 'TECNICO_MEDIO' | 'TECNICO_SUPERIOR' | 'LICENCIATURA' | 'ESPECIALIZACION' | 'MAESTRIA' | 'DOCTORADO';
export type EstadoCivil = 'SOLTERO' | 'CASADO' | 'DIVORCIADO' | 'VIUDO' | 'UNION_LIBRE';

// Solo aplica a cuentas EVALUADOR: lo que un ADMIN puede otorgarle sección
// por sección (ver Permiso en el backend).
export type Permiso =
  | 'POSTULANTES_VER' | 'POSTULANTES_EDITAR'
  | 'BENEFICIARIOS_VER' | 'BENEFICIARIOS_EDITAR'
  | 'PROGRAMAS_VER' | 'PROGRAMAS_EDITAR'
  | 'EVALUACIONES_VER' | 'EVALUACIONES_EDITAR'
  | 'REPORTES_VER';

// Respuesta del backend para listados paginados (ver UsuariosAdminComponent).
export interface PageResponse<T> {
  contenido: T[];
  pagina: number;
  tamano: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface UsuarioRegistroRequest {
  nombre: string;
  apellidoPaterno: string;
  apellidoMaterno?: string;
  correo: string;
  ci: string;
  ciExtension?: string;
  genero: Genero;
  fechaNacimiento: string;
  autoidentificacionEtnica?: string;
  nivelEducativo: NivelEducativo;
  idCiudad: number;
  telefono?: string;
  estadoCivil: EstadoCivil;
  idCiudadNacimiento: number;
  provinciaNacimiento?: string;
  direccionDomicilio?: string;
  carreras?: string[];
}

export interface UsuarioActualizarRequest {
  nombre: string;
  apellidoPaterno: string;
  apellidoMaterno?: string;
  ci: string;
  ciExtension?: string;
  genero: Genero;
  fechaNacimiento: string;
  autoidentificacionEtnica?: string;
  nivelEducativo: NivelEducativo;
  idCiudad: number;
  telefono?: string;
  estadoCivil: EstadoCivil;
  idCiudadNacimiento: number;
  provinciaNacimiento?: string;
  direccionDomicilio?: string;
  carreras?: string[];
}

export interface UsuarioCrearRequest {
  nombre: string;
  apellidoPaterno: string;
  apellidoMaterno?: string;
  correo: string;
  ci: string;
  ciExtension?: string;
  rol: RolUsuario;
  // Solo tiene efecto si rol === 'EVALUADOR'; se ignora para los demás.
  permisos?: Permiso[];
  // Ídem: ids de programa. Vacío/ausente significa "sin restricción, ve
  // todos los programas" (ver Usuario.programasAsignados en el backend).
  programasAsignados?: number[];
}

export interface UsuarioEditarBasicoRequest {
  nombre: string;
  apellidoPaterno: string;
  apellidoMaterno?: string;
  ci: string;
  ciExtension?: string;
}

export interface LoginRequest {
  correo: string;
  contrasena: string;
}

export interface UsuarioResponse {
  id: number;
  nombre: string;
  apellidoPaterno: string;
  apellidoMaterno?: string;
  nombreCompleto: string;
  correo: string;
  ci: string;
  ciExtension?: string;
  rol: RolUsuario;
  fechaRegistro: string;
  activo: boolean;
  emailVerificado?: boolean;
  identidadVerificada?: boolean;
  debeCambiarPassword?: boolean;
  // Solo tiene valores reales para EVALUADOR; ya viene resuelto (si nunca
  // se configuró, el backend ya lo rellenó con los permisos por defecto).
  permisos?: Permiso[];
  // Ídem, pero SIN un default: vacío significa literalmente "sin
  // restricción, ve todos los programas" (ver Usuario.programasAsignados).
  programasAsignados?: number[];
  genero: Genero;
  fechaNacimiento: string;
  edad: number;
  autoidentificacionEtnica?: string;
  nivelEducativo: NivelEducativo;
  idCiudad?: number;
  ciudad?: string;
  idPais?: number;
  pais?: string;
  telefono?: string;
  estadoCivil?: EstadoCivil;
  idCiudadNacimiento?: number;
  ciudadNacimiento?: string;
  idPaisNacimiento?: number;
  paisNacimiento?: string;
  provinciaNacimiento?: string;
  direccionDomicilio?: string;
  carreras?: string[];
  // Solo viene con valor en la respuesta de login; en el resto de los
  // endpoints (perfil, listados, etc.) no viene y hay que conservar el
  // que ya se tenía guardado en sesión.
  token?: string;
}

export interface ReenviarVerificacionRequest {
  correo: string;
}

export interface OlvidePasswordRequest {
  correo: string;
}

export interface RestablecerPasswordRequest {
  token: string;
  contrasenaNueva: string;
}

export interface CambiarPasswordRequest {
  idUsuario: number;
  contrasenaActual: string;
  contrasenaNueva: string;
}

export interface CambiarPasswordObligatorioRequest {
  idUsuario: number;
  contrasenaNueva: string;
}

// Solo ADMIN, y solo contra cuentas EVALUADOR/POSTULANTE (ver
// UsuarioServiceImpl.cambiarPasswordAdmin en el backend): para cuando la
// persona olvidó su contraseña. No pide la actual.
export interface AdminCambiarPasswordRequest {
  contrasenaNueva: string;
}
