export type EstadoCorreo = 'PENDIENTE' | 'ENVIANDO' | 'ENVIADO' | 'FALLIDO' | 'REEMPLAZADO' | 'SIMULADO';
export type TipoCorreo = 'VERIFICACION_CUENTA' | 'RECUPERACION_CONTRASENA' | 'CUENTA_CREADA' | 'RECHAZO_IDENTIDAD' | 'CORRECCION_CARNET' | 'RESULTADO_POSTULACION' | 'RECORDATORIO' | 'DOCUMENTO_OBSERVADO';

/** No incluye el contenido: puede llevar contraseñas temporales o enlaces de acceso. */
export interface CorreoResponse {
  id: number;
  tipo: TipoCorreo;
  destinatario: string;
  asunto: string;
  estado: EstadoCorreo;
  intentos: number;
  creado: string;
  ultimoIntento: string | null;
  proximoIntento: string | null;
  enviado: string | null;
  error: string | null;
  puedeReintentarse: boolean;
}

export type ResumenCorreos = Record<EstadoCorreo, number>;
