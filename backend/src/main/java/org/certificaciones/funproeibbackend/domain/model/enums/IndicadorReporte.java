package org.certificaciones.funproeibbackend.domain.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum IndicadorReporte {
    // Una persona que completó dos programas cuenta en cada uno; PERSONAS la cuenta una sola vez.
    CANTIDAD("Beneficiarios"),
    PERSONAS("Personas distintas"),
    PORCENTAJE("% del total"),
    PROMEDIO_PUNTAJE("Puntaje promedio");

    private final String titulo;
}
