package org.certificaciones.funproeibbackend.infrastructure.storage;

import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.infrastructure.config.AlmacenamientoS3Config;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.utils.Md5Utils;

import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Random;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contra el bucket de verdad: solo corre con PROBAR_BUCKET_REAL=si y las variables APP_STORAGE_S3_*. Borra lo que sube. */
@EnabledIfEnvironmentVariable(named = "PROBAR_BUCKET_REAL", matches = "si")
@DisplayName("Almacenamiento en el bucket real")
class AlmacenamientoBucketRealTest {

    private static final String BUCKET = System.getenv("APP_STORAGE_S3_BUCKET");
    private static final String ENDPOINT = System.getenv("APP_STORAGE_S3_ENDPOINT");

    private final String carpeta = "pruebas-" + UUID.randomUUID();
    private S3Client cliente;
    private AlmacenamientoArchivosS3 almacenamiento;

    @BeforeEach
    void setUp() {
        cliente = new AlmacenamientoS3Config().s3Client(ENDPOINT, System.getenv("APP_STORAGE_S3_REGION"),
                System.getenv("APP_STORAGE_S3_CLAVE_ID"), System.getenv("APP_STORAGE_S3_CLAVE_SECRETA"));
        almacenamiento = new AlmacenamientoArchivosS3(cliente, BUCKET, 9);
    }

    @AfterEach
    void borrarLoSubido() {
        for (String nombre : new String[]{"v1.pdf", "v2.pdf", "mal.pdf"}) {
            almacenamiento.eliminar(carpeta + "/" + nombre, "error");
        }
        assertThat(cliente.listObjectVersions(l -> l.bucket(BUCKET).prefix(carpeta)).versions()).isEmpty();
    }

    @Test
    @DisplayName("Dos versiones conviven byte por byte, nadie las lee sin permiso y borrar una no toca la otra")
    void versiones() throws Exception {
        byte[] uno = new byte[10 * 1024 * 1024 - 200_000];
        byte[] dos = new byte[50_000];
        new Random(1).nextBytes(uno);
        new Random(2).nextBytes(dos);
        String ruta1 = almacenamiento.guardar(carpeta, "v1.pdf", uno, "error");
        String ruta2 = almacenamiento.guardar(carpeta, "v2.pdf", dos, "error");

        // Otra conexión, como después de reiniciar el servidor.
        setUp();
        assertThat(almacenamiento.obtener(ruta1, "v1.pdf", "no está", "error").getContenido()).isEqualTo(uno);
        assertThat(almacenamiento.obtener(ruta2, "v2.pdf", "no está", "error").getContenido()).isEqualTo(dos);

        var anonimo = (HttpURLConnection) URI.create(ENDPOINT + "/" + BUCKET + "/" + ruta1).toURL().openConnection();
        assertThat(anonimo.getResponseCode()).isIn(401, 403);

        almacenamiento.eliminar(ruta1, "error");
        assertThatThrownBy(() -> almacenamiento.obtener(ruta1, "v1.pdf", "no está", "error")).isInstanceOf(ResourceNotFoundException.class);
        assertThat(almacenamiento.obtener(ruta2, "v2.pdf", "no está", "error").getContenido()).isEqualTo(dos);
    }

    @Test
    @DisplayName("El proveedor rechaza un archivo que no coincide con su suma")
    void archivoDanado() {
        assertThatThrownBy(() -> cliente.putObject(p -> p.bucket(BUCKET).key(carpeta + "/mal.pdf")
                .contentMD5(Md5Utils.md5AsBase64("original".getBytes())), RequestBody.fromBytes("alterado".getBytes())))
                .isInstanceOfSatisfying(S3Exception.class, e -> assertThat(e.statusCode()).isEqualTo(400));
    }
}
