import { Pipe, PipeTransform } from '@angular/core';

const CON_TILDE: Record<string, string> = {
  TECNICO_MEDIO: 'Técnico medio', TECNICO_SUPERIOR: 'Técnico superior', ESPECIALIZACION: 'Especialización', MAESTRIA: 'Maestría', PREFIERO_NO_INDICAR: 'Prefiere no indicar', UNION_LIBRE: 'Unión libre',
};

/** Valor de una lista del servidor (PREFIERO_NO_INDICAR) como texto normal (Prefiero no indicar). */
@Pipe({ name: 'legible' })
export class LegiblePipe implements PipeTransform {
  transform(valor: string | null | undefined): string {
    if (!valor) return '';
    const texto = valor.toLowerCase().replaceAll('_', ' ');
    return CON_TILDE[valor] ?? texto.charAt(0).toUpperCase() + texto.slice(1);
  }
}

/** Fecha AAAA-MM-DD como se lee aquí: DD/MM/AAAA. */
@Pipe({ name: 'fecha' })
export class FechaPipe implements PipeTransform {
  transform(valor: string | null | undefined): string {
    return valor ? valor.slice(0, 10).split('-').reverse().join('/') : '';
  }
}
