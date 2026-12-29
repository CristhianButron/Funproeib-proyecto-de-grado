/** Abre un archivo ya descargado en otra pestaña. */
export function abrirBlob(blob: Blob): void {
  const url = URL.createObjectURL(blob);
  window.open(url, '_blank', 'noopener');
  setTimeout(() => URL.revokeObjectURL(url), 60000);
}

/** El enlace lo escribió un postulante: nunca abrir "javascript:" u otros esquemas. */
export function esEnlaceWeb(url: string | null): boolean {
  return /^https?:\/\//i.test(url ?? '');
}

export function abrirEnlace(url: string): void {
  if (esEnlaceWeb(url)) window.open(url, '_blank', 'noopener');
}
