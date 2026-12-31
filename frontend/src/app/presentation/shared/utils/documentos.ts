import { CategoriaDocumento, TipoDocumento } from '../../../domain/models/documento.model';

export const CATEGORIAS: { valor: CategoriaDocumento; label: string }[] = [
  { valor: 'IDENTIDAD', label: 'Identidad' },
  { valor: 'ACADEMICO', label: 'Académico' },
  { valor: 'LABORAL', label: 'Laboral' },
  { valor: 'RESPALDO_INSTITUCIONAL', label: 'Respaldo institucional' },
  { valor: 'OTRO', label: 'Otro' },
];

export const FORMATOS: { valor: TipoDocumento; label: string }[] = [
  { valor: 'PDF', label: 'PDF' },
  { valor: 'WORD', label: 'Word' },
  { valor: 'PNG', label: 'Imagen PNG' },
  { valor: 'ENLACE', label: 'Enlace' },
];

export function labelCategoria(categoria: CategoriaDocumento | null): string {
  return CATEGORIAS.find(c => c.valor === categoria)?.label ?? 'Sin clasificar';
}

/** Hoy en AAAA-MM-DD, según el reloj de quien usa la pantalla (toISOString daría la fecha UTC). */
export function hoy(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}
