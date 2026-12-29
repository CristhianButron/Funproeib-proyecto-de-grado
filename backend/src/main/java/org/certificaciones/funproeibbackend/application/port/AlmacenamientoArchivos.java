package org.certificaciones.funproeibbackend.application.port;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;


// Sigue la suerte de la operación en curso: si se revierte, lo guardado se quita y lo eliminado se conserva.
// Dónde viven los archivos subidos (disco local o un servicio externo, según app.storage.tipo); las rutas son siempre relativas a la raíz del almacenamiento.
public interface AlmacenamientoArchivos {

    /** Guarda el contenido y devuelve la ruta relativa que hay que persistir. */
    String guardar(String carpeta, String nombreArchivo, byte[] contenido, String mensajeError);

    ArchivoDescargable obtener(String ruta, String nombreArchivo, String mensajeNoDisponible, String mensajeErrorLectura);

    void eliminar(String ruta, String mensajeError);
}
