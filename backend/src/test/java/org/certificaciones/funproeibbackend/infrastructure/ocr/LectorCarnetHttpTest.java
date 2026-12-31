package org.certificaciones.funproeibbackend.infrastructure.ocr;

import com.sun.net.httpserver.HttpServer;
import org.certificaciones.funproeibbackend.domain.model.DatosCarnet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("LectorCarnetHttp - llamada al servicio de lectura")
class LectorCarnetHttpTest {

    private HttpServer servidor;
    private int estado = 200;
    private String respuesta = "{}";
    private String claveRecibida;
    private String cuerpoRecibido;
    private LectorCarnetHttp lector;

    @BeforeEach
    void iniciar() throws Exception {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/leer", intercambio -> {
            claveRecibida = intercambio.getRequestHeaders().getFirst("X-Ocr-Clave");
            cuerpoRecibido = new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1);
            byte[] cuerpo = respuesta.getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().add("Content-Type", "application/json");
            intercambio.sendResponseHeaders(estado, cuerpo.length);
            intercambio.getResponseBody().write(cuerpo);
            intercambio.close();
        });
        servidor.start();
        lector = new LectorCarnetHttp("http://127.0.0.1:" + servidor.getAddress().getPort(), "secreta", 5);
    }

    @AfterEach
    void detener() {
        servidor.stop(0);
    }

    private DatosCarnet leer() {
        return lector.leer(new byte[]{1}, new byte[]{2});
    }

    @Test
    @DisplayName("Envía las dos fotos con la clave y entiende la respuesta")
    void lectura() {
        respuesta = """
                {"ci":{"valor":"1234567","confianza":0.98},"complemento":{"valor":"1B","confianza":0.98},"nombres":null,"apellidos":null,
                 "nombreCompleto":{"valor":"ÁNGEL ÑAUPA","confianza":0.91},
                 "ciReverso":{"valor":"7654321","confianza":0.9},"vencimiento":{"valor":"2033-05-02","confianza":0.9},"milisegundos":1500}""";
        DatosCarnet datos = leer();
        assertThat(datos.ci()).isEqualTo(new DatosCarnet.Campo("1234567", 0.98));
        assertThat(datos.complemento().valor()).isEqualTo("1B");
        assertThat(datos.nombres()).isNull();
        assertThat(datos.ciReverso().valor()).isEqualTo("7654321");
        assertThat(datos.vencimiento().valor()).isEqualTo("2033-05-02");
        assertThat(datos.nombreCompleto().valor()).isEqualTo("ÁNGEL ÑAUPA");
        assertThat(claveRecibida).isEqualTo("secreta");
        assertThat(cuerpoRecibido).contains("name=\"anverso\"; filename=", "name=\"reverso\"; filename=");
    }

    @Test
    @DisplayName("Una foto dañada es ilegible; un servicio caído se reintenta")
    void errores() {
        estado = 422;
        assertThat(leer()).isEqualTo(DatosCarnet.ILEGIBLE);
        estado = 503;
        assertThatThrownBy(this::leer).isInstanceOf(RestClientException.class);
    }

    @Test
    @DisplayName("Sin dirección configurada queda desactivado")
    void desactivado() {
        assertThat(new LectorCarnetHttp("", "", 5).habilitado()).isFalse();
    }
}
