package org.certificaciones.funproeibbackend.domain.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AgrupacionReporte {
    PROGRAMA("Programa"),
    TIPO_PROGRAMA("Tipo de programa"),
    ANIO("Año en que finalizó"),
    GENERO("Género"),
    CIUDAD("Ciudad"),
    PAIS("País"),
    NIVEL_EDUCATIVO("Nivel educativo"),
    RESULTADO("Resultado final");

    private final String titulo;
}
