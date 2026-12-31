export type RolUsuario = 'POSTULANTE' | 'ADMIN' | 'EVALUADOR';
export type Genero = 'MASCULINO' | 'FEMENINO' | 'OTRO' | 'PREFIERO_NO_INDICAR';
export type NivelEducativo = 'SECUNDARIA' | 'TECNICO_MEDIO' | 'TECNICO_SUPERIOR' | 'LICENCIATURA' | 'ESPECIALIZACION' | 'MAESTRIA' | 'DOCTORADO';
export type EstadoCivil = 'SOLTERO' | 'CASADO' | 'DIVORCIADO' | 'VIUDO' | 'UNION_LIBRE';

// Solo aplica a cuentas EVALUADOR: lo que un ADMIN puede otorgarle sección por sección.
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
  /** La habilitó la lectura del carnet; ninguna persona la revisó todavía. */
  verificadaAutomaticamente?: boolean;
  debeCambiarPassword?: boolean;
  // Con valor = se le pidió corregir las fotos del carnet y todavía no lo hizo.
  motivoCorreccion?: string;
  correccionVence?: string;
  // Solo con valores reales para EVALUADOR; ya viene resuelto con los permisos por defecto si nunca se configuró.
  permisos?: Permiso[];
  // Ídem, pero sin default: vacío significa literalmente "sin restricción, ve todos los programas".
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
  // Solo viene con valor en la respuesta de login; en el resto hay que conservar el que ya se tenía en sesión.
  token?: string;
}

export type ResultadoCampo = 'COINCIDE' | 'NO_COINCIDE' | 'NO_LEGIBLE' | 'REVISAR_COMPLEMENTO';

export interface CampoCarnet {
  declarado: string;
  leido?: string;
  resultado: ResultadoCampo;
}

// Lectura automática del carnet. Sin estado = nunca se pidió; los campos solo vienen cuando está LISTA.
export interface LecturaCarnet {
  habilitado: boolean;
  estado?: 'PENDIENTE' | 'LISTA' | 'FALLIDA';
  fechaLectura?: string;
  ci?: CampoCarnet;
  nombres?: CampoCarnet;
  apellidos?: CampoCarnet;
  vencimiento?: string;
  vencido?: boolean;
  // Solo viene si el número del reverso no es el del anverso.
  ciReverso?: string;
}

// Lo que ve quien abre el enlace para corregir las fotos de su carnet.
export interface CorreccionPendiente {
  motivo: string;
  vence: string;
}

// Cuánto tardó una revisión de identidad y si la lectura estaba a la vista.
export interface MedicionRevision {
  segundos: number;
  conOcr: boolean;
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

// Solo ADMIN contra EVALUADOR/POSTULANTE, para cuando la persona olvidó su contraseña; no pide la actual.
export interface AdminCambiarPasswordRequest {
  contrasenaNueva: string;
}
