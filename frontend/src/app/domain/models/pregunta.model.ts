export type TipoRespuesta = 'TEXTO' | 'NUMERO' | 'FECHA' | 'BOOLEANO' | 'SELECCION_UNICA' | 'SELECCION_MULTIPLE';

export interface PreguntaRequest {
  idPrograma: number;
  enunciado: string;
  orden?: number;
  tipo: TipoRespuesta;
  obligatoria: boolean;
  opciones?: string[];
  /** Número o fecha AAAA-MM-DD, según el tipo. */
  minimo?: string;
  maximo?: string;
  idPreguntaCondicion?: number;
  valorCondicion?: string;
}

export interface PreguntaResponse {
  id: number;
  idPrograma: number;
  enunciado: string;
  orden: number;
  tipo: TipoRespuesta;
  obligatoria: boolean;
  opciones: string[];
  minimo: string | null;
  maximo: string | null;
  /** Si está presente, la pregunta solo aplica cuando aquella se respondió con valorCondicion. */
  idPreguntaCondicion: number | null;
  valorCondicion: string | null;
}

export interface RespuestaRequest {
  idPostulacion: number;
  idPregunta: number;
  respuesta: string;
}

export interface RespuestaResponse {
  id: number;
  idPregunta: number;
  enunciado: string;
  tipo: TipoRespuesta;
  /** Número con punto, fecha AAAA-MM-DD, SI/NO, la opción elegida, o una opción por línea. */
  respuesta: string;
}
