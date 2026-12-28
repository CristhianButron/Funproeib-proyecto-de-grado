export type MotivoListaNegra = 'ABANDONO' | 'CONDUCTA' | 'INCUMPLIMIENTO';

export interface ListaNegraRequest {
  ciPostulante: string;
  motivo: MotivoListaNegra;
  observaciones?: string;
}

export interface ListaNegraResponse {
  id: number;
  ciPostulante: string;
  nombrePostulante?: string;
  motivo: MotivoListaNegra;
  observaciones?: string;
  fechaRegistro: string;
  registradoPorNombre: string;
  activo: boolean;
}

export interface ListaNegraCandidatoResponse {
  idUsuario: number;
  nombreCompleto: string;
  ci: string;
  programas: string[];
}
