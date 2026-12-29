package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoModulo;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Avance por módulo: reglas de registro y cálculo del progreso")
class AvanceModuloTest {

    private final Programa programa = Programa.builder().id(1L).build();
    private final Modulo modulo = Modulo.builder().id(5L).programa(programa).build();

    private AvanceModulo avance() {
        return AvanceModulo.de(Postulacion.builder().programa(programa).estado(EstadoPostulacion.ACEPTADA).build(), modulo);
    }

    private static List<AvanceModulo> avances(EstadoModulo... estados) {
        return Arrays.stream(estados).map(e -> AvanceModulo.builder().estado(e).build()).toList();
    }

    @Test
    @DisplayName("Sin nada registrado: 0 %, todo sin información y nada reprobado")
    void sinInformacionNoEsReprobado() {
        assertThat(ResumenAvance.calcular(4, List.of())).isEqualTo(new ResumenAvance(4, 0, 0, 0, 4, 0));
        assertThat(ResumenAvance.calcular(2, avances(EstadoModulo.SIN_INFORMACION))).isEqualTo(new ResumenAvance(2, 0, 0, 0, 2, 0));
    }

    @Test
    @DisplayName("Solo los aprobados suman al porcentaje; cada estado se cuenta aparte")
    void cuentaCadaEstado() {
        assertThat(ResumenAvance.calcular(5, avances(EstadoModulo.APROBADO, EstadoModulo.APROBADO, EstadoModulo.REPROBADO, EstadoModulo.EN_CURSO)))
                .isEqualTo(new ResumenAvance(5, 2, 1, 1, 1, 40));
    }

    @Test
    @DisplayName("100 % solo con todos aprobados, y sin porcentaje si el programa no tiene módulos")
    void extremos() {
        AvanceModulo[] casi = avances(EstadoModulo.APROBADO).toArray(AvanceModulo[]::new);
        assertThat(ResumenAvance.calcular(300, java.util.Collections.nCopies(299, casi[0])).porcentaje()).isEqualTo(99);
        assertThat(ResumenAvance.calcular(3, java.util.Collections.nCopies(3, casi[0])).porcentaje()).isEqualTo(100);
        assertThat(ResumenAvance.calcular(0, List.of()).porcentaje()).isNull();
    }

    @Test
    @DisplayName("Aprobar o reprobar exige nota o evidencia; en curso no")
    void exigeRespaldo() {
        assertThatThrownBy(() -> avance().registrar(EstadoModulo.APROBADO, null, " ")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> avance().registrar(EstadoModulo.REPROBADO, null, null)).isInstanceOf(BusinessException.class);
        avance().registrar(EstadoModulo.APROBADO, null, "Acta 12");
        avance().registrar(EstadoModulo.REPROBADO, BigDecimal.ZERO, null);
        avance().registrar(EstadoModulo.EN_CURSO, null, null);
    }

    @Test
    @DisplayName("La nota va de 0 a 100, y volver a sin información borra nota y evidencia")
    void notaYLimpieza() {
        assertThatThrownBy(() -> avance().registrar(EstadoModulo.APROBADO, new BigDecimal("100.01"), null)).hasMessageContaining("0 y 100");
        assertThatThrownBy(() -> avance().registrar(EstadoModulo.APROBADO, new BigDecimal("-1"), null)).hasMessageContaining("0 y 100");
        AvanceModulo a = avance();
        a.registrar(EstadoModulo.APROBADO, new BigDecimal("80"), "Acta");
        a.registrar(EstadoModulo.SIN_INFORMACION, new BigDecimal("80"), "Acta");
        assertThat(a.getNota()).isNull();
        assertThat(a.getEvidencia()).isNull();
    }

    @Test
    @DisplayName("Solo para postulaciones aceptadas y módulos de su programa")
    void soloAceptadasDeSuPrograma() {
        Postulacion pendiente = Postulacion.builder().programa(programa).estado(EstadoPostulacion.PENDIENTE).build();
        assertThatThrownBy(() -> AvanceModulo.de(pendiente, modulo)).hasMessageContaining("ACEPTADAS");
        Postulacion deOtro = Postulacion.builder().programa(Programa.builder().id(2L).build()).estado(EstadoPostulacion.ACEPTADA).build();
        assertThatThrownBy(() -> AvanceModulo.de(deOtro, modulo)).isInstanceOf(BusinessException.class);
    }
}
