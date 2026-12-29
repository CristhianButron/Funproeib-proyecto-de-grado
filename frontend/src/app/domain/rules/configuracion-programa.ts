import { ProgramaResponse } from '../models/programa.model';
import { hoy } from './fechas';

export type PasoConfiguracion = 'datos' | 'descripcion' | 'requisitos' | 'preguntas' | 'criterios' | 'evaluadores';
/** 'falta' impide abrir el programa; 'recomendado' solo se advierte; 'listo' no necesita nada más. */
export type EstadoPaso = 'listo' | 'falta' | 'recomendado';

export interface RevisionPaso {
  id: PasoConfiguracion;
  estado: EstadoPaso;
  detalle: string;
}

export interface ConfiguracionPrograma {
  programa: ProgramaResponse;
  requisitos: number;
  preguntas: number;
  criteriosActivos: number;
  /** Null si quien configura no puede ver las asignaciones: ese paso no se le muestra. */
  evaluadores: number | null;
}

/** Revisa la configuración paso a paso y dice, en palabras, cómo está cada uno. */
export function revisarConfiguracion(c: ConfiguracionPrograma, fecha: string = hoy()): RevisionPaso[] {
  const sinContenido = c.requisitos + c.preguntas === 0;
  const pasos: RevisionPaso[] = [
    { id: 'datos', ...revisarDatos(c.programa, fecha) },
    { id: 'descripcion', ...revisarDescripcion(c.programa) },
    c.requisitos > 0
      ? { id: 'requisitos', estado: 'listo', detalle: cantidad(c.requisitos, 'documento', 'documentos') }
      : { id: 'requisitos', estado: sinContenido ? 'recomendado' : 'listo', detalle: 'No se pedirá ningún documento' },
    c.preguntas > 0
      ? { id: 'preguntas', estado: 'listo', detalle: cantidad(c.preguntas, 'pregunta', 'preguntas') }
      : { id: 'preguntas', estado: sinContenido ? 'recomendado' : 'listo', detalle: 'No se hará ninguna pregunta' },
    c.criteriosActivos > 0
      ? { id: 'criterios', estado: 'listo', detalle: cantidad(c.criteriosActivos, 'criterio activo', 'criterios activos') }
      : { id: 'criterios', estado: 'falta', detalle: 'Sin criterios activos no se puede calificar a nadie' },
  ];
  if (c.evaluadores !== null) {
    pasos.push({
      id: 'evaluadores', estado: 'listo',
      detalle: c.evaluadores > 0 ? cantidad(c.evaluadores, 'persona asignada', 'personas asignadas') : 'Califica cualquier evaluador con permiso',
    });
  }
  return pasos;
}

export function puedeAbrirse(pasos: RevisionPaso[]): boolean {
  return pasos.length > 0 && pasos.every(p => p.estado !== 'falta');
}

function revisarDatos(p: ProgramaResponse, fecha: string): Omit<RevisionPaso, 'id'> {
  if (p.fechaFin < fecha) return { estado: 'falta', detalle: 'La fecha de fin ya pasó' };
  if (p.fechaInicio <= fecha) return { estado: 'recomendado', detalle: 'La fecha de inicio ya llegó: revisa si aún quieres recibir postulaciones' };
  return { estado: 'listo', detalle: `Inicia el ${p.fechaInicio.split('-').reverse().join('/')} · ${cantidad(p.cuposDisponibles, 'cupo', 'cupos')}` };
}

function revisarDescripcion(p: ProgramaResponse): Omit<RevisionPaso, 'id'> {
  if (!p.descripcion?.trim()) return { estado: 'recomendado', detalle: 'Sin descripción, el público no sabrá de qué trata' };
  if (p.modulos.length === 0) return { estado: 'recomendado', detalle: 'Sin módulos no podrás registrar el avance de los beneficiarios' };
  return { estado: 'listo', detalle: `Con descripción y ${cantidad(p.modulos.length, 'módulo', 'módulos')}` };
}

function cantidad(n: number, uno: string, varios: string): string {
  return `${n} ${n === 1 ? uno : varios}`;
}
