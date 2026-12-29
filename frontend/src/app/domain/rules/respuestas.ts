import { PreguntaResponse, TipoRespuesta } from '../models/pregunta.model';

// Anticipan en pantalla las reglas de PreguntaPostulacion en el backend, que es quien decide.

export const NOMBRE_TIPO: Record<TipoRespuesta, string> = {
  TEXTO: 'Texto', NUMERO: 'Número', FECHA: 'Fecha', BOOLEANO: 'Sí / No',
  SELECCION_UNICA: 'Selección única', SELECCION_MULTIPLE: 'Selección múltiple',
};

export const esSeleccion = (tipo: TipoRespuesta): boolean => tipo === 'SELECCION_UNICA' || tipo === 'SELECCION_MULTIPLE';
export const admiteRango = (tipo: TipoRespuesta): boolean => tipo === 'NUMERO' || tipo === 'FECHA';
export const puedeCondicionar = (tipo: TipoRespuesta): boolean => tipo === 'BOOLEANO' || tipo === 'SELECCION_UNICA';

/** Preguntas que corresponden según lo ya respondido (id de pregunta → respuesta guardada). */
export function preguntasQueAplican(preguntas: PreguntaResponse[], respuestas: Record<number, string | undefined>): PreguntaResponse[] {
  const aplica = (q: PreguntaResponse): boolean => {
    if (q.idPreguntaCondicion === null) return true;
    const condicion = preguntas.find(p => p.id === q.idPreguntaCondicion);
    return !!condicion && aplica(condicion) && respuestas[condicion.id] === q.valorCondicion;
  };
  return preguntas.filter(aplica);
}

/** Mensaje de error, o null si la respuesta es válida. */
export function errorDeRespuesta(q: PreguntaResponse, valor: string | undefined): string | null {
  const v = valor?.trim();
  if (!v) return 'Campo requerido';
  if (q.tipo === 'NUMERO') {
    if (!/^-?\d{1,15}([.,]\d{1,6})?$/.test(v)) return 'Escribe un número, por ejemplo 12 o 3.5';
    const n = Number(v.replace(',', '.'));
    if (q.minimo !== null && n < Number(q.minimo)) return `El mínimo es ${q.minimo}`;
    if (q.maximo !== null && n > Number(q.maximo)) return `El máximo es ${q.maximo}`;
  }
  if (q.tipo === 'FECHA') {
    // AAAA-MM-DD se ordena igual como texto que como fecha.
    if (q.minimo !== null && v < q.minimo) return `La fecha más antigua permitida es ${fechaLegible(q.minimo)}`;
    if (q.maximo !== null && v > q.maximo) return `La fecha más reciente permitida es ${fechaLegible(q.maximo)}`;
  }
  return null;
}

/** La respuesta guardada, escrita para una persona. */
export function respuestaLegible(tipo: TipoRespuesta, respuesta: string): string {
  switch (tipo) {
    case 'FECHA': return fechaLegible(respuesta);
    case 'BOOLEANO': return respuesta === 'SI' ? 'Sí' : 'No';
    case 'SELECCION_MULTIPLE': return respuesta.split('\n').join(', ');
    default: return respuesta;
  }
}

/** "Entre 0 y 10", "Desde 01/01/2026"… o vacío si no hay límites. */
export function rangoLegible(q: PreguntaResponse): string {
  const ver = (v: string) => q.tipo === 'FECHA' ? fechaLegible(v) : v;
  if (q.minimo !== null && q.maximo !== null) return `Entre ${ver(q.minimo)} y ${ver(q.maximo)}`;
  if (q.minimo !== null) return `Desde ${ver(q.minimo)}`;
  if (q.maximo !== null) return `Hasta ${ver(q.maximo)}`;
  return '';
}

function fechaLegible(iso: string): string {
  return iso.split('-').reverse().join('/');
}
