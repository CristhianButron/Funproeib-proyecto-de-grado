package org.certificaciones.funproeibbackend.infrastructure.ocr;

import org.certificaciones.funproeibbackend.application.port.LectorCarnet;
import org.certificaciones.funproeibbackend.domain.model.DatosCarnet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Duration;

// Lectura con PaddleOCR, que corre en un servicio aparte (carpeta ocr/ del repositorio).
@Component
public class LectorCarnetHttp implements LectorCarnet {

    private final RestClient cliente;

    public LectorCarnetHttp(@Value("${app.ocr.url:}") String url, @Value("${app.ocr.clave:}") String clave,
                            @Value("${app.ocr.espera-segundos:120}") int esperaSegundos) {
        if (url.isBlank()) {
            cliente = null;
            return;
        }
        SimpleClientHttpRequestFactory conexion = new SimpleClientHttpRequestFactory();
        conexion.setConnectTimeout(Duration.ofSeconds(10));
        conexion.setReadTimeout(Duration.ofSeconds(esperaSegundos));
        cliente = RestClient.builder().baseUrl(url).defaultHeader("X-Ocr-Clave", clave).requestFactory(conexion).build();
    }

    @Override
    public boolean habilitado() {
        return cliente != null;
    }

    @Override
    public DatosCarnet leer(byte[] anverso, byte[] reverso) {
        MultiValueMap<String, Object> fotos = new LinkedMultiValueMap<>();
        fotos.add("anverso", foto(anverso));
        fotos.add("reverso", foto(reverso));
        try {
            return cliente.post().uri("/leer").body(fotos).retrieve().body(DatosCarnet.class);
        } catch (HttpClientErrorException.UnprocessableContent e) {
            // La foto está dañada: reintentar daría lo mismo.
            return DatosCarnet.ILEGIBLE;
        }
    }

    // Sin nombre de archivo, el otro lado no la reconoce como archivo.
    private static ByteArrayResource foto(byte[] contenido) {
        return new ByteArrayResource(contenido) {
            @Override
            public String getFilename() {
                return "carnet";
            }
        };
    }
}
