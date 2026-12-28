const ZONA = 'America/La_Paz';

/** Fecha de hoy en Bolivia, como YYYY-MM-DD. toISOString() da la de UTC, que desde las 20:00 ya es la de mañana. */
export function hoy(ahora: Date = new Date()): string {
  return new Intl.DateTimeFormat('sv-SE', { timeZone: ZONA, year: 'numeric', month: '2-digit', day: '2-digit' }).format(ahora);
}

/** Un programa cuenta como finalizado desde el propio día de fechaFin (igual que Programa.haFinalizado en el backend). */
export function programaFinalizo(programa: { fechaFin: string } | null | undefined, fecha: string = hoy()): boolean {
  return !!programa && programa.fechaFin <= fecha;
}
