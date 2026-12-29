package org.certificaciones.funproeibbackend.infrastructure.storage;

import com.sun.net.httpserver.HttpServer;
import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.infrastructure.config.AlmacenamientoS3Config;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Usa el cliente real contra un servidor HTTP mínimo, que conserva copias ocultas como B2. No reemplaza probar con el bucket real. */
@DisplayName("Almacenamiento externo compatible con S3")
class AlmacenamientoArchivosS3Test {

    // "clave\u0000versión" -> contenido
    private final Map<String, byte[]> copias = new ConcurrentSkipListMap<>();
    private final List<String> peticiones = new ArrayList<>();
    private HttpServer servidor;
    private boolean caido;
    private String sumaRecibida;
    private AlmacenamientoArchivosS3 almacenamiento;

    @BeforeEach
    void setUp() throws Exception {
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/", intercambio -> {
            String metodo = intercambio.getRequestMethod();
            String consulta = String.valueOf(intercambio.getRequestURI().getQuery());
            String clave = intercambio.getRequestURI().getPath().replaceFirst("^/mi-bucket/?", "");
            byte[] cuerpo = intercambio.getRequestBody().readAllBytes();
            peticiones.add(metodo + " " + clave);
            int estado = 200;
            byte[] respuesta = new byte[0];
            if (caido) {
                estado = 403;
            } else if (metodo.equals("PUT")) {
                sumaRecibida = intercambio.getRequestHeaders().getFirst("Content-MD5");
                copias.put(clave + "\u0000v" + peticiones.size(), cuerpo);
            } else if (metodo.equals("DELETE")) {
                copias.remove(clave + "\u0000" + consulta.replaceFirst(".*versionId=", ""));
                estado = 204;
            } else if (consulta.contains("versions")) {
                respuesta = listado().getBytes();
            } else {
                respuesta = copias.entrySet().stream().filter(c -> c.getKey().startsWith(clave + "\u0000"))
                        .map(Map.Entry::getValue).findFirst().orElse(null);
                if (respuesta == null) {
                    estado = 404;
                    respuesta = "<Error><Code>NoSuchKey</Code></Error>".getBytes();
                }
            }
            intercambio.sendResponseHeaders(estado, respuesta.length == 0 ? -1 : respuesta.length);
            if (respuesta.length > 0) {
                intercambio.getResponseBody().write(respuesta);
            }
            intercambio.close();
        });
        servidor.start();
        almacenamiento = crear(9);
    }

    @AfterEach
    void tearDown() {
        servidor.stop(0);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private AlmacenamientoArchivosS3 crear(long maximoGb) {
        var cliente = new AlmacenamientoS3Config().s3Client(
                "http://localhost:" + servidor.getAddress().getPort(), "us-east-005", "id", "secreto");
        return new AlmacenamientoArchivosS3(cliente, "mi-bucket", maximoGb);
    }

    private String listado() {
        StringBuilder xml = new StringBuilder("<ListVersionsResult><IsTruncated>false</IsTruncated>");
        copias.forEach((id, contenido) -> xml.append("<Version><Key>").append(id.split("\u0000")[0]).append("</Key><VersionId>")
                .append(id.split("\u0000")[1]).append("</VersionId><Size>").append(contenido.length).append("</Size></Version>"));
        return xml.append("</ListVersionsResult>").toString();
    }

    @Test
    @DisplayName("Devuelve el mismo contenido que se guardó")
    void guardarYObtener() {
        String ruta = almacenamiento.guardar("postulacion-5", "u__título.pdf", "%PDF hola".getBytes(), "error");

        ArchivoDescargable archivo = almacenamiento.obtener(ruta, "título.pdf", "no está", "error");

        assertThat(ruta).isEqualTo("postulacion-5/u__título.pdf");
        assertThat(archivo.getContenido()).isEqualTo("%PDF hola".getBytes());
        assertThat(archivo.getContentType()).isEqualTo("application/pdf");
        assertThat(archivo.getNombreArchivo()).isEqualTo("título.pdf");
    }

    @Test
    @DisplayName("Al eliminar borra todas las copias de ese archivo y ninguna de otro con nombre parecido")
    void eliminar_borraCopiasOcultas() {
        almacenamiento.guardar("usuario-7", "carnet.jpg", "uno".getBytes(), "error");
        almacenamiento.guardar("usuario-7", "carnet.jpg", "dos".getBytes(), "error");
        almacenamiento.guardar("usuario-7", "carnet.jpg2", "otro".getBytes(), "error");

        almacenamiento.eliminar("usuario-7/carnet.jpg", "error");

        assertThat(copias.keySet()).singleElement().asString().startsWith("usuario-7/carnet.jpg2");
    }

    @Test
    @DisplayName("Si la operación se revierte, quita lo que ya se había subido")
    void revertir_quitaLoSubido() {
        TransactionSynchronizationManager.initSynchronization();
        almacenamiento.guardar("postulacion-5", "a.pdf", "x".getBytes(), "error");
        assertThat(copias).hasSize(1);

        TransactionSynchronizationManager.getSynchronizations()
                .forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

        assertThat(copias).isEmpty();
    }

    @Test
    @DisplayName("Envía la suma MD5 para que el proveedor rechace un archivo dañado")
    void guardar_enviaSuma() throws Exception {
        byte[] contenido = "%PDF hola".getBytes();
        almacenamiento.guardar("postulacion-5", "a.pdf", contenido, "error");

        assertThat(sumaRecibida).isEqualTo(Base64.getEncoder().encodeToString(MessageDigest.getInstance("MD5").digest(contenido)));
    }

    @Test
    @DisplayName("Una subida fallida no ocupa espacio: se vuelve a medir en la siguiente")
    void subidaFallida_noOcupaEspacio() {
        almacenamiento.guardar("c", "a.pdf", new byte[1], "error");
        caido = true;
        assertThatThrownBy(() -> almacenamiento.guardar("c", "b.pdf", new byte[1], "error")).isInstanceOf(UncheckedIOException.class);
        caido = false;
        peticiones.clear();

        almacenamiento.guardar("c", "b.pdf", new byte[1], "error");

        assertThat(peticiones).containsExactly("GET ", "PUT c/b.pdf");
    }

    @Test
    @DisplayName("Pasado el tope rechaza la subida sin enviar nada")
    void tope_rechazaAntesDeSubir() {
        copias.put("viejo.pdf\u0000v0", new byte[1000]);
        AlmacenamientoArchivosS3 sinEspacio = crear(0);

        assertThatThrownBy(() -> sinEspacio.guardar("c", "a.pdf", new byte[1], "error"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("espacio");
        assertThat(peticiones).noneMatch(p -> p.startsWith("PUT"));
    }

    @Test
    @DisplayName("Distingue un archivo que no existe de un servicio que falla")
    void errores() {
        assertThatThrownBy(() -> almacenamiento.obtener("c/no.pdf", "no.pdf", "ya no está", "error"))
                .isInstanceOf(ResourceNotFoundException.class).hasMessage("ya no está");
        caido = true;
        assertThatThrownBy(() -> almacenamiento.obtener("c/no.pdf", "no.pdf", "ya no está", "no se pudo leer"))
                .isInstanceOf(UncheckedIOException.class).hasMessage("no se pudo leer");
        assertThatThrownBy(() -> almacenamiento.guardar("c", "a.pdf", new byte[1], "no se pudo guardar"))
                .isInstanceOf(UncheckedIOException.class).hasMessage("no se pudo guardar");
    }
}
