package org.certificaciones.funproeibbackend.application.usuarios.service;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.port.AlmacenamientoArchivos;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.validation.TipoArchivoValidator;

import java.util.Set;
import java.util.UUID;

// Las fotos del carnet que sube la persona, al registrarse o al corregirlas.
final class FotosCarnet {

    private static final Set<String> EXTENSIONES = Set.of("png", "jpg", "jpeg");
    private static final long TAMANO_MAXIMO_BYTES = 10L * 1024 * 1024;

    private FotosCarnet() {
    }

    static void validar(ArchivoSubido archivo, String lado) {
        if (archivo == null || archivo.estaVacio()) {
            throw new BusinessException("Debes subir la foto del " + lado + " de tu carnet de identidad");
        }
        if (archivo.tamano() > TAMANO_MAXIMO_BYTES) {
            throw new BusinessException("La foto del " + lado + " del carnet supera el tamaño máximo permitido (10MB)");
        }
        String extension = archivo.extension();
        if (!EXTENSIONES.contains(extension)) {
            throw new BusinessException("La foto del " + lado + " del carnet debe ser una imagen JPG o PNG");
        }

        // No alcanza con la extensión: cualquiera puede renombrar otro archivo a ".jpg" (ver TipoArchivoValidator).
        if (!TipoArchivoValidator.contenidoCoincideConExtension(archivo.contenido(), extension)) {
            throw new BusinessException("La foto del " + lado + " del carnet no es una imagen JPG o PNG válida "
                    + "(¿se renombró un archivo de otro tipo?)");
        }
    }

    // Un nombre distinto cada vez: así una corrección que se revierte no pisa la foto anterior.
    static String guardar(AlmacenamientoArchivos almacenamiento, Long idUsuario, String lado, ArchivoSubido archivo) {
        return almacenamiento.guardar("usuario-" + idUsuario, "carnet-" + lado + "-" + UUID.randomUUID() + "." + archivo.extension(),
                archivo.contenido(), "No se pudo guardar la foto del carnet");
    }
}
