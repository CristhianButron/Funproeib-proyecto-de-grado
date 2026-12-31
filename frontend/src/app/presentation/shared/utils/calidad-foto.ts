// Avisa si la foto de un carnet es muy pequeña o está borrosa antes de enviarla. Todo ocurre en el navegador y nunca impide continuar.

const LADO_ANALISIS = 1000;
const LADO_MINIMO = 800;
// Medido con carnets ficticios (ocr/pruebas/carnets_ficticios.py): las nítidas dan 0,1 o más, y las borrosas, 0,004 o menos.
const NITIDEZ_MINIMA = 0.015;

/** Cuánto cambia cada píxel respecto a sus vecinos, comparado con el contraste de la foto: así una foto oscura no parece borrosa. */
export function medirNitidez(gris: ArrayLike<number>, ancho: number, alto: number): number {
  const varianza = (n: number, suma: number, cuadrados: number) => cuadrados / n - (suma / n) ** 2;
  let n = 0, sumaBorde = 0, cuadradosBorde = 0, suma = 0, cuadrados = 0;
  for (let y = 1; y < alto - 1; y++) {
    for (let x = 1; x < ancho - 1; x++) {
      const i = y * ancho + x;
      const borde = 4 * gris[i] - gris[i - 1] - gris[i + 1] - gris[i - ancho] - gris[i + ancho];
      n++;
      sumaBorde += borde;
      cuadradosBorde += borde * borde;
      suma += gris[i];
      cuadrados += gris[i] * gris[i];
    }
  }
  return n ? varianza(n, sumaBorde, cuadradosBorde) / Math.max(varianza(n, suma, cuadrados), 1) : 0;
}

export function avisoDeCalidad(ancho: number, alto: number, nitidez: number): string | null {
  if (Math.max(ancho, alto) < LADO_MINIMO) {
    return `La foto es muy pequeña (${ancho} × ${alto} píxeles) y quizá no se pueda leer. Toma otra más cerca o con mejor calidad.`;
  }
  if (nitidez < NITIDEZ_MINIMA) {
    return 'La foto parece borrosa. Toma otra con buena luz y sin mover el celular.';
  }
  return null;
}

/** El aviso para mostrar, o null si la foto se ve bien o no se pudo analizar (el servidor valida el archivo). */
export async function revisarFoto(archivo: File): Promise<string | null> {
  try {
    const imagen = await createImageBitmap(archivo);
    const { width, height } = imagen;
    const escala = Math.min(1, LADO_ANALISIS / Math.max(width, height));
    const ancho = Math.max(1, Math.round(width * escala)), alto = Math.max(1, Math.round(height * escala));
    const lienzo = document.createElement('canvas');
    lienzo.width = ancho;
    lienzo.height = alto;
    const contexto = lienzo.getContext('2d', { willReadFrequently: true })!;
    contexto.imageSmoothingQuality = 'high';
    contexto.drawImage(imagen, 0, 0, ancho, alto);
    imagen.close();
    const rgba = contexto.getImageData(0, 0, ancho, alto).data;
    const gris = new Float32Array(ancho * alto);
    for (let i = 0; i < gris.length; i++) gris[i] = 0.299 * rgba[4 * i] + 0.587 * rgba[4 * i + 1] + 0.114 * rgba[4 * i + 2];
    return avisoDeCalidad(width, height, medirNitidez(gris, ancho, alto));
  } catch {
    return null;
  }
}
