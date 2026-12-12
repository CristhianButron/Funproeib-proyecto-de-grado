package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Postulacion - ciclo de vida")
class PostulacionTest {

    private Postulacion en(EstadoPostulacion estado) {
        return Postulacion.builder().estado(estado).programa(Programa.builder().fechaFin(LocalDate.now().plusDays(1)).build()).build();
    }

    // Tabla completa: cada una de las 36 combinaciones se prueba, las que no figuran deben rechazarse.
    @ParameterizedTest(name = "{0} solo puede pasar a {1}")
    @CsvSource(delimiter = '|', value = {
            "INCOMPLETA | PENDIENTE,RECHAZADA,BLOQUEADA",
            "PENDIENTE  | INCOMPLETA,EVALUADA,RECHAZADA,BLOQUEADA",
            "EVALUADA   | ACEPTADA,RECHAZADA",
            "ACEPTADA   | EVALUADA",
            "RECHAZADA  | EVALUADA,INCOMPLETA",
            "BLOQUEADA  | EVALUADA,INCOMPLETA"})
    void tablaDeTransiciones(EstadoPostulacion origen, String destinos) {
        EnumSet<EstadoPostulacion> validos = EnumSet.noneOf(EstadoPostulacion.class);
        Arrays.stream(destinos.split(",")).map(EstadoPostulacion::valueOf).forEach(validos::add);

        for (EstadoPostulacion destino : EstadoPostulacion.values()) {
            Postulacion p = en(origen);
            if (validos.contains(destino)) {
                p.cambiarEstado(destino);
                assertThat(p.getEstado()).isEqualTo(destino);
            } else {
                assertThatThrownBy(() -> p.cambiarEstado(destino)).isInstanceOf(BusinessException.class);
                assertThat(p.getEstado()).isEqualTo(origen);
            }
        }
    }

    @Test
    @DisplayName("No se reabre una ACEPTADA que ya tiene aprovechamiento registrado")
    void reabrirConAprovechamiento_lanzaExcepcion() {
        Postulacion p = en(EstadoPostulacion.ACEPTADA);
        p.registrarAprovechamiento(EstadoAprovechamiento.ABANDONO, LocalDate.now());
        assertThatThrownBy(() -> p.cambiarEstado(EstadoPostulacion.EVALUADA))
                .isInstanceOf(BusinessException.class).hasMessageContaining("ABANDONO");
    }
}
