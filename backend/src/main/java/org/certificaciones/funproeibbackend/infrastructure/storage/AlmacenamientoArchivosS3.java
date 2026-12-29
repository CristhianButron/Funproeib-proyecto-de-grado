package org.certificaciones.funproeibbackend.infrastructure.storage;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.port.AlmacenamientoArchivos;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.infrastructure.transaction.TransaccionActual;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectVersionsRequest;
import software.amazon.awssdk.services.s3.model.ListObjectVersionsResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.utils.Md5Utils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Consumer;

// Guarda los archivos en un servicio compatible con S3 (Backblaze B2, Cloudflare R2, Amazon S3). El bucket debe ser privado.
@Component
@ConditionalOnProperty(name = "app.storage.tipo", havingValue = "s3")
public class AlmacenamientoArchivosS3 implements AlmacenamientoArchivos {

    private static final Logger log = LoggerFactory.getLogger(AlmacenamientoArchivosS3.class);
    private static final long BYTES_POR_GB = 1_000_000_000L;
    private static final long SIN_CALCULAR = -1;

    private final S3Client s3;
    private final String bucket;
    private final long maximoBytes;
    // Se calcula una vez y luego se acumula: recorrer el bucket en cada subida gastaría las consultas gratuitas.
    private long bytesUsados = SIN_CALCULAR;

    public AlmacenamientoArchivosS3(S3Client s3, @Value("${app.storage.s3.bucket}") String bucket,
                                    @Value("${app.storage.s3.maximo-gb:9}") long maximoGb) {
        this.s3 = s3;
        this.bucket = bucket;
        this.maximoBytes = maximoGb * BYTES_POR_GB;
    }

    @Override
    public String guardar(String carpeta, String nombreArchivo, byte[] contenido, String mensajeError) {
        String clave = carpeta + "/" + nombreArchivo;
        try {
            reservar(contenido.length);
            // Antes de enviar: si la respuesta se pierde, el archivo pudo quedar guardado igual.
            TransaccionActual.alRevertir("quitar un archivo que quedó sin registro", () -> borrar(clave, mensajeError));
            // Con la suma MD5, el proveedor rechaza un archivo que llegó dañado en vez de guardarlo.
            s3.putObject(p -> p.bucket(bucket).key(clave).contentType(TipoContenido.de(nombreArchivo)).contentMD5(Md5Utils.md5AsBase64(contenido)),
                    RequestBody.fromBytes(contenido));
        } catch (SdkException e) {
            olvidarUso();
            throw fallo(mensajeError, e);
        }
        return clave;
    }

    @Override
    public ArchivoDescargable obtener(String ruta, String nombreArchivo, String mensajeNoDisponible, String mensajeErrorLectura) {
        try {
            return ArchivoDescargable.builder()
                    .contenido(s3.getObjectAsBytes(g -> g.bucket(bucket).key(ruta)).asByteArray())
                    .contentType(TipoContenido.de(ruta))
                    .nombreArchivo(nombreArchivo)
                    .build();
        } catch (NoSuchKeyException e) {
            throw new ResourceNotFoundException(mensajeNoDisponible);
        } catch (SdkException e) {
            throw fallo(mensajeErrorLectura, e);
        }
    }

    @Override
    public void eliminar(String ruta, String mensajeError) {
        TransaccionActual.alConfirmar("borrar un archivo eliminado", () -> borrar(ruta, mensajeError));
    }

    // B2 conserva una copia oculta de lo borrado por nombre: hay que borrar cada copia por su id para que desaparezca de verdad.
    private void borrar(String clave, String mensajeError) {
        try {
            recorrer(clave, pagina -> {
                pagina.versions().stream().filter(v -> v.key().equals(clave)).forEach(v -> {
                    borrarCopia(clave, v.versionId());
                    liberar(v.size());
                });
                pagina.deleteMarkers().stream().filter(m -> m.key().equals(clave)).forEach(m -> borrarCopia(clave, m.versionId()));
            });
        } catch (SdkException e) {
            throw fallo(mensajeError, e);
        }
    }

    private void borrarCopia(String clave, String idCopia) {
        s3.deleteObject(d -> d.bucket(bucket).key(clave).versionId(idCopia));
    }

    // Tope propio, por debajo del límite gratuito del proveedor: es preferible rechazar una subida a generar un cobro.
    private synchronized void reservar(long bytes) {
        if (bytesUsados == SIN_CALCULAR) {
            long[] suma = {0};
            recorrer("", pagina -> pagina.versions().forEach(v -> suma[0] += v.size()));
            bytesUsados = suma[0];
            log.info("Almacenamiento usado: {} MB de {} MB", bytesUsados / 1_000_000, maximoBytes / 1_000_000);
        }
        if (bytesUsados + bytes > maximoBytes) {
            log.error("Almacenamiento lleno: {} MB usados. No se aceptan más archivos.", bytesUsados / 1_000_000);
            throw new BusinessException("No se pueden recibir más archivos por ahora: se llenó el espacio disponible. Avisa al equipo de FUNPROEIB ANDES.");
        }
        bytesUsados += bytes;
    }

    // No se sabe si el archivo llegó a guardarse: la próxima subida vuelve a medir, para no contar espacio de más ni de menos.
    private synchronized void olvidarUso() {
        bytesUsados = SIN_CALCULAR;
    }

    private synchronized void liberar(long bytes) {
        if (bytesUsados != SIN_CALCULAR) {
            bytesUsados = Math.max(0, bytesUsados - bytes);
        }
    }

    private void recorrer(String prefijo, Consumer<ListObjectVersionsResponse> accion) {
        String clave = null;
        String version = null;
        ListObjectVersionsResponse pagina;
        do {
            pagina = s3.listObjectVersions(ListObjectVersionsRequest.builder()
                    .bucket(bucket).prefix(prefijo).keyMarker(clave).versionIdMarker(version).build());
            accion.accept(pagina);
            clave = pagina.nextKeyMarker();
            version = pagina.nextVersionIdMarker();
        } while (Boolean.TRUE.equals(pagina.isTruncated()));
    }

    private static UncheckedIOException fallo(String mensaje, SdkException causa) {
        return new UncheckedIOException(mensaje, new IOException(causa));
    }
}
