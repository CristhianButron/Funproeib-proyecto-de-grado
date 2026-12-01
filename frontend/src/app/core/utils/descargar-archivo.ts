// Fuerza la descarga de un blob ya obtenido (p. ej. de DocumentoService.obtenerArchivo)
// en vez de solo abrirlo en una pestaña nueva: crea un <a download> temporal,
// que es la única forma de elegir el nombre del archivo guardado desde JS.
export function descargarBlob(blob: Blob, nombreArchivo: string): void {
  const url = URL.createObjectURL(blob);
  const enlace = document.createElement('a');
  enlace.href = url;
  enlace.download = nombreArchivo;
  enlace.click();
  setTimeout(() => URL.revokeObjectURL(url), 60000);
}
