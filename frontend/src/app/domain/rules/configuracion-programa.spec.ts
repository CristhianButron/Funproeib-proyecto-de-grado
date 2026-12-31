import { ProgramaResponse } from '../models/programa.model';
import { ConfiguracionPrograma, puedeAbrirse, revisarConfiguracion } from './configuracion-programa';

const programa = {
  id: 1, nombre: 'Curso', fechaInicio: '2027-02-01', fechaFin: '2027-06-01', cuposDisponibles: 20, descripcion: 'Texto', modulos: [{ nombre: 'Uno' }],
} as ProgramaResponse;
const completa: ConfiguracionPrograma = { programa, requisitos: 2, preguntas: 1, criteriosActivos: 5, evaluadores: 0 };
const HOY = '2027-01-10';

function estados(cambios: Partial<ConfiguracionPrograma>) {
  return Object.fromEntries(revisarConfiguracion({ ...completa, ...cambios }, HOY).map(p => [p.id, p.estado]));
}

describe('revisarConfiguracion', () => {
  it('completa: todo listo y se puede abrir; no asignar evaluadores es válido', () => {
    const pasos = revisarConfiguracion(completa, HOY);
    expect(pasos.map(p => p.estado)).toEqual(Array(6).fill('listo'));
    expect(puedeAbrirse(pasos)).toBe(true);
    expect(pasos[0].detalle).toBe('Inicia el 01/02/2027 · 20 cupos');
  });

  it('impide abrir sin criterios activos o con la fecha de fin pasada', () => {
    expect(estados({ criteriosActivos: 0 })['criterios']).toBe('falta');
    expect(puedeAbrirse(revisarConfiguracion({ ...completa, criteriosActivos: 0 }, HOY))).toBe(false);
    expect(estados({ programa: { ...programa, fechaInicio: '2026-01-01', fechaFin: '2027-01-09' } })['datos']).toBe('falta');
  });

  it('pedir solo documentos o solo preguntas está bien; no pedir nada se advierte', () => {
    expect(estados({ preguntas: 0 })['preguntas']).toBe('listo');
    expect(estados({ requisitos: 0, preguntas: 0 })).toMatchObject({ requisitos: 'recomendado', preguntas: 'recomendado' });
  });

  it('advierte sin impedir: falta de descripción, de módulos o inicio ya cumplido', () => {
    for (const cambio of [{ descripcion: ' ' }, { modulos: [] }, { fechaInicio: HOY }]) {
      const pasos = revisarConfiguracion({ ...completa, programa: { ...programa, ...cambio } }, HOY);
      expect(pasos.filter(p => p.estado === 'recomendado')).toHaveLength(1);
      expect(puedeAbrirse(pasos)).toBe(true);
    }
  });

  it('omite evaluadores para quien no puede verlos, y sin revisar no se puede abrir', () => {
    expect(estados({ evaluadores: null })).not.toHaveProperty('evaluadores');
    expect(puedeAbrirse([])).toBe(false);
  });
});
