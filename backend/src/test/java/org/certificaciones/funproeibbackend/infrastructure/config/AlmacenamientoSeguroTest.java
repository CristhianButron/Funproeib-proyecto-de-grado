package org.certificaciones.funproeibbackend.infrastructure.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Configuración segura del almacenamiento")
class AlmacenamientoSeguroTest {

    @Test
    @DisplayName("En Render no arranca guardando en el disco; en local sí")
    void discoLocal() {
        assertThatThrownBy(() -> new AlmacenamientoSeguro("local", true, "", "", "", "", ""))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("APP_STORAGE_TIPO=s3");
        assertThatCode(() -> new AlmacenamientoSeguro("local", false, "", "", "", "", "")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Con s3 dice qué variables faltan, sin mostrar valores")
    void variablesFaltantes() {
        assertThatThrownBy(() -> new AlmacenamientoSeguro("s3", true, "https://x", "r", " ", "id", ""))
                .hasMessage("Faltan variables para guardar archivos: APP_STORAGE_S3_BUCKET, APP_STORAGE_S3_CLAVE_SECRETA");
        assertThatCode(() -> new AlmacenamientoSeguro("s3", true, "https://x", "r", "b", "id", "s")).doesNotThrowAnyException();
    }
}
