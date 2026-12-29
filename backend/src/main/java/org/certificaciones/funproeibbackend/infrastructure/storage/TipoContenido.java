package org.certificaciones.funproeibbackend.infrastructure.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class TipoContenido {

    private static final String DESCONOCIDO = "application/octet-stream";

    private TipoContenido() {
    }

    /** Según la extensión; el contenido real ya se validó al subir (ver TipoArchivoValidator). */
    static String de(String nombreArchivo) {
        try {
            String tipo = Files.probeContentType(Path.of(nombreArchivo));
            return tipo != null ? tipo : DESCONOCIDO;
        } catch (IOException e) {
            return DESCONOCIDO;
        }
    }
}
