package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Documento - revisión y versiones")
class DocumentoTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 28, 10, 30);

    private Documento entregado(EstadoPostulacion estado) {
        Documento documento = Documento.builder().postulacion(Postulacion.builder().estado(estado).build()).build();
        documento.agregarVersion("p/uno.pdf", TipoDocumento.PDF, 2L, "Ana", AHORA);
        return documento;
    }

    @Test
    @DisplayName("La corrección es otra versión: la observada conserva su archivo, autor, motivo y revisor")
    void corregir_conservaLaAnterior() {
        Documento documento = entregado(EstadoPostulacion.PENDIENTE);
        documento.observar("  Falta el sello ", 9L, "Luis", AHORA.plusDays(1));
        documento.agregarVersion("p/dos.pdf", TipoDocumento.PDF, 2L, "Ana", AHORA.plusDays(2));

        assertThat(documento.getEstado()).isEqualTo(EstadoDocumento.PENDIENTE);
        assertThat(documento.getRutaArchivo()).isEqualTo("p/dos.pdf");
        assertThat(documento.getVersiones()).hasSize(2);
        assertThat(documento.version(1)).get().satisfies(v -> {
            assertThat(v.getRutaArchivo()).isEqualTo("p/uno.pdf");
            assertThat(v.getNombreAutor()).isEqualTo("Ana");
            assertThat(v.getFechaCarga()).isEqualTo(AHORA);
            assertThat(v.getEstado()).isEqualTo(EstadoDocumento.OBSERVADO);
            assertThat(v.getMotivo()).isEqualTo("Falta el sello");
            assertThat(v.getNombreRevisor()).isEqualTo("Luis");
        });
        assertThat(documento.rutasDeArchivos()).containsExactly("p/uno.pdf", "p/dos.pdf");
    }

    @Test
    @DisplayName("Solo se entrega otra versión si la actual está observada")
    void agregarVersion_soloSiEstaObservado() {
        Documento documento = entregado(EstadoPostulacion.PENDIENTE);
        assertThatThrownBy(() -> documento.agregarVersion("x", TipoDocumento.PDF, 2L, "Ana", AHORA))
                .isInstanceOf(BusinessException.class).hasMessageContaining("en revisión");
        documento.aprobar(9L, "Luis", AHORA);
        assertThatThrownBy(() -> documento.agregarVersion("x", TipoDocumento.PDF, 2L, "Ana", AHORA))
                .isInstanceOf(BusinessException.class).hasMessageContaining("aprobado");
        assertThat(documento.getVersiones()).hasSize(1);
    }

    @Test
    @DisplayName("Observar exige un motivo de hasta 500 caracteres")
    void observar_exigeMotivo() {
        Documento documento = entregado(EstadoPostulacion.PENDIENTE);
        for (String motivo : new String[]{null, "", "   ", "x".repeat(501)}) {
            assertThatThrownBy(() -> documento.observar(motivo, 9L, "Luis", AHORA)).isInstanceOf(BusinessException.class);
        }
        assertThat(documento.getEstado()).isEqualTo(EstadoDocumento.PENDIENTE);
    }

    @Test
    @DisplayName("Uno aprobado se puede observar; uno observado no se aprueba ni se observa de nuevo")
    void transiciones() {
        Documento documento = entregado(EstadoPostulacion.INCOMPLETA);
        documento.aprobar(9L, "Luis", AHORA);
        documento.observar("Era de otra persona", 9L, "Luis", AHORA);
        assertThatThrownBy(() -> documento.aprobar(9L, "Luis", AHORA)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> documento.observar("otra vez", 9L, "Luis", AHORA)).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("No se observa un documento de una postulación ya evaluada")
    void observar_fueraDeTramite() {
        Documento documento = entregado(EstadoPostulacion.EVALUADA);
        assertThatThrownBy(() -> documento.observar("tarde", 9L, "Luis", AHORA))
                .isInstanceOf(BusinessException.class).hasMessageContaining("en trámite");
    }

    @Test
    @DisplayName("Solo se puede quitar una primera entrega sin revisar")
    void puedeQuitarse() {
        Documento documento = entregado(EstadoPostulacion.PENDIENTE);
        assertThat(documento.puedeQuitarse()).isTrue();
        documento.observar("Ilegible", 9L, "Luis", AHORA);
        assertThat(documento.puedeQuitarse()).isFalse();
        documento.agregarVersion("p/dos.pdf", TipoDocumento.PDF, 2L, "Ana", AHORA);
        assertThat(documento.puedeQuitarse()).isFalse();
    }
}
