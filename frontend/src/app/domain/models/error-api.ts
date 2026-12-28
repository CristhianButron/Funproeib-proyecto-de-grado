/** Error de una operación, ya traducido: las pantallas no necesitan saber que detrás hay HTTP. */
export class ErrorApi extends Error {
  constructor(
    /** Mensaje del backend para el usuario; null si no hubo (sin conexión, error inesperado): la pantalla usa el suyo. */
    readonly mensaje: string | null,
    readonly estado: number,
  ) {
    super(mensaje ?? `Error ${estado}`);
  }
}
