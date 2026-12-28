import { PreguntaResponse } from '../models/pregunta.model';
import { errorDeRespuesta, preguntasQueAplican, rangoLegible, respuestaLegible } from './respuestas';

const pregunta = (cambios: Partial<PreguntaResponse>): PreguntaResponse => ({
  id: 1, idPrograma: 9, enunciado: '¿?', orden: 1, tipo: 'TEXTO', obligatoria: true, opciones: [],
  minimo: null, maximo: null, idPreguntaCondicion: null, valorCondicion: null, ...cambios,
});

describe('respuestas', () => {
  it('valida número y rango con los extremos incluidos', () => {
    const q = pregunta({ tipo: 'NUMERO', minimo: '0', maximo: '10' });
    for (const v of ['0', '10', '3,5']) expect(errorDeRespuesta(q, v)).toBeNull();
    for (const v of ['', 'doce', '1e5', '-1', '10.5']) expect(errorDeRespuesta(q, v)).not.toBeNull();
  });

  it('valida el rango de fechas', () => {
    const q = pregunta({ tipo: 'FECHA', minimo: '2026-01-01' });
    expect(errorDeRespuesta(q, '2026-01-01')).toBeNull();
    expect(errorDeRespuesta(q, '2025-12-31')).toContain('01/01/2026');
    expect(rangoLegible(q)).toBe('Desde 01/01/2026');
  });

  it('muestra las condicionales solo si toda la cadena se cumple', () => {
    const preguntas = [
      pregunta({ id: 1, tipo: 'BOOLEANO' }),
      pregunta({ id: 2, idPreguntaCondicion: 1, valorCondicion: 'SI' }),
      pregunta({ id: 3, idPreguntaCondicion: 2, valorCondicion: 'Salud' }),
    ];
    const ids = (r: Record<number, string>) => preguntasQueAplican(preguntas, r).map(q => q.id);
    expect(ids({})).toEqual([1]);
    expect(ids({ 1: 'SI', 2: 'Salud' })).toEqual([1, 2, 3]);
    expect(ids({ 1: 'NO', 2: 'Salud' })).toEqual([1]);
  });

  it('escribe la respuesta para una persona', () => {
    expect(respuestaLegible('FECHA', '2026-02-05')).toBe('05/02/2026');
    expect(respuestaLegible('BOOLEANO', 'SI')).toBe('Sí');
    expect(respuestaLegible('SELECCION_MULTIPLE', 'Quechua\nAymara')).toBe('Quechua, Aymara');
  });
});
