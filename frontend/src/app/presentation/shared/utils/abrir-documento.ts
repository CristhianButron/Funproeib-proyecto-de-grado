/** Abre un archivo ya descargado en otra pestaña. */
export function abrirBlob(blob: Blob): void {
  const url = URL.createObjectURL(blob);
  window.open(url, '_blank', 'noopener');
  setTimeout(() => URL.revokeObjectURL(url), 60000);
}

/** Abre un enlace cargado por un postulante. Devuelve false, sin abrirlo, si no es una dirección web (p. ej. "javascript:"). */
export function abrirEnlace(url: string): boolean {
  if (!/^https?:\/\//i.test(url)) return false;
  window.open(url, '_blank', 'noopener');
  return true;
}
