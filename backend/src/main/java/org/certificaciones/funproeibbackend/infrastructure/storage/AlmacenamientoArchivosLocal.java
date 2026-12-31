package org.certificaciones.funproeibbackend.infrastructure.storage;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.infrastructure.transaction.TransaccionActual;
import org.certificaciones.funproeibbackend.application.port.AlmacenamientoArchivos;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

// Guarda los archivos en disco bajo app.uploads.dir, sin permitir salir de esa carpeta (path traversal).
@Component
@ConditionalOnProperty(name = "app.storage.tipo", havingValue = "local", matchIfMissing = true)
public class AlmacenamientoArchivosLocal implements AlmacenamientoArchivos {

    private final Path raiz;

    public AlmacenamientoArchivosLocal(@Value("${app.uploads.dir:uploads}") String uploadsDir) {
        this.raiz = Paths.get(uploadsDir).toAbsolutePath().normalize();
    }

    @Override
    public String guardar(String carpeta, String nombreArchivo, byte[] contenido, String mensajeError) {
        Path carpetaDestino = raiz.resolve(carpeta).normalize();
        Path destino = carpetaDestino.resolve(nombreArchivo).normalize();
        if (!carpetaDestino.startsWith(raiz) || !destino.startsWith(carpetaDestino)) {
            throw new BusinessException("Nombre de archivo inválido");
        }
        boolean esNuevo = !Files.exists(destino);
        try {
            Files.createDirectories(carpetaDestino);
            Files.write(destino, contenido);
        } catch (IOException e) {
            throw new UncheckedIOException(mensajeError, e);
        }
        if (esNuevo) {
            TransaccionActual.alRevertir("quitar un archivo que quedó sin registro", () -> borrar(destino, mensajeError));
        }
        return carpeta + "/" + nombreArchivo;
    }

    @Override
    public ArchivoDescargable obtener(String ruta, String nombreArchivo, String mensajeNoDisponible, String mensajeErrorLectura) {
        Path archivo = raiz.resolve(ruta).normalize();
        if (!archivo.startsWith(raiz) || !Files.exists(archivo)) {
            throw new ResourceNotFoundException(mensajeNoDisponible);
        }
        try {
            return ArchivoDescargable.builder()
                    .contenido(Files.readAllBytes(archivo))
                    .contentType(TipoContenido.de(ruta))
                    .nombreArchivo(nombreArchivo)
                    .build();
        } catch (IOException e) {
            throw new UncheckedIOException(mensajeErrorLectura, e);
        }
    }

    @Override
    public void eliminar(String ruta, String mensajeError) {
        Path archivo = raiz.resolve(ruta).normalize();
        if (!archivo.startsWith(raiz)) {
            return;
        }
        TransaccionActual.alConfirmar("borrar un archivo eliminado", () -> borrar(archivo, mensajeError));
    }

    private void borrar(Path archivo, String mensajeError) {
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException e) {
            throw new UncheckedIOException(mensajeError, e);
        }
    }
}
