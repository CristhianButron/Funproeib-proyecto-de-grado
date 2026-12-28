package org.certificaciones.funproeibbackend.domain.validation;

import java.util.Map;
import java.util.function.Predicate;

// Valida los primeros bytes ("magic bytes") de un archivo contra su extensión, para que no baste con renombrarlo.
public final class TipoArchivoValidator {

    private static final Map<String, Predicate<byte[]>> FIRMAS = Map.of(
            "pdf", cabecera -> empiezaCon(cabecera, 0x25, 0x50, 0x44, 0x46), // %PDF
            "png", cabecera -> empiezaCon(cabecera, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            "jpg", cabecera -> empiezaCon(cabecera, 0xFF, 0xD8, 0xFF),
            "jpeg", cabecera -> empiezaCon(cabecera, 0xFF, 0xD8, 0xFF),
            "doc", cabecera -> empiezaCon(cabecera, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1), // OLE2
            "docx", cabecera -> empiezaCon(cabecera, 0x50, 0x4B, 0x03, 0x04) // .docx es un .zip (OOXML): basta la firma de ZIP
    );

    private TipoArchivoValidator() {
    }

    // true si la extensión no tiene firma conocida, o si el contenido coincide con la firma esperada.
    public static boolean contenidoCoincideConExtension(byte[] cabecera, String extension) {
        Predicate<byte[]> firma = FIRMAS.get(extension);
        if (firma == null || cabecera == null) {
            return true;
        }
        return firma.test(cabecera);
    }

    private static boolean empiezaCon(byte[] cabecera, int... esperados) {
        if (cabecera.length < esperados.length) {
            return false;
        }
        for (int i = 0; i < esperados.length; i++) {
            if ((cabecera[i] & 0xFF) != esperados[i]) {
                return false;
            }
        }
        return true;
    }
}
