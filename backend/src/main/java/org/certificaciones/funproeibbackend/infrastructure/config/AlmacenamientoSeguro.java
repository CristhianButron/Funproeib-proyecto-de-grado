package org.certificaciones.funproeibbackend.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.TreeMap;

// Impide arrancar con una configuración que perdería archivos sin avisar. Si falla en un despliegue, Render deja en marcha la versión anterior.
@Component
public class AlmacenamientoSeguro {

    // Render define RENDER=true en todos sus servicios.
    public AlmacenamientoSeguro(@Value("${app.storage.tipo:local}") String tipo, @Value("${RENDER:false}") boolean enRender,
                                @Value("${app.storage.s3.endpoint:}") String endpoint, @Value("${app.storage.s3.region:}") String region,
                                @Value("${app.storage.s3.bucket:}") String bucket, @Value("${app.storage.s3.clave-id:}") String claveId,
                                @Value("${app.storage.s3.clave-secreta:}") String claveSecreta) {
        if (!"s3".equalsIgnoreCase(tipo)) {
            if (enRender) {
                throw new IllegalStateException("En Render los archivos del disco se borran en cada reinicio: "
                        + "define APP_STORAGE_TIPO=s3 y las variables APP_STORAGE_S3_*");
            }
            return;
        }
        var faltantes = new TreeMap<>(Map.of("APP_STORAGE_S3_ENDPOINT", endpoint, "APP_STORAGE_S3_REGION", region,
                "APP_STORAGE_S3_BUCKET", bucket, "APP_STORAGE_S3_CLAVE_ID", claveId, "APP_STORAGE_S3_CLAVE_SECRETA", claveSecreta));
        faltantes.values().removeIf(valor -> !valor.isBlank());
        if (!faltantes.isEmpty()) {
            throw new IllegalStateException("Faltan variables para guardar archivos: " + String.join(", ", faltantes.keySet()));
        }
    }
}
