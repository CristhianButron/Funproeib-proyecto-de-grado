package org.certificaciones.funproeibbackend.domain.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// Únicos datos de una persona que puede mostrar un reporte. Los personales nunca vienen elegidos de antemano.
@Getter
@RequiredArgsConstructor
public enum CampoReporte {
    NOMBRE("Nombre completo", false),
    CI("CI", true),
    CORREO("Correo", true),
    TELEFONO("Teléfono", true),
    GENERO("Género", false),
    EDAD("Edad", false),
    NIVEL_EDUCATIVO("Nivel educativo", false),
    AUTOIDENTIFICACION("Autoidentificación", true),
    CIUDAD("Ciudad", false),
    PAIS("País", false),
    PROGRAMA("Programa", false),
    TIPO_PROGRAMA("Tipo de programa", false),
    EDICION("Edición", false),
    FECHA_FIN("Finalizó", false),
    RESULTADO("Resultado final", false),
    PUNTAJE("Puntaje de evaluación", false);

    private final String titulo;
    private final boolean personal;
}
