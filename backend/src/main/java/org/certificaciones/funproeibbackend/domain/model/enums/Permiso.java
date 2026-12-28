package org.certificaciones.funproeibbackend.domain.model.enums;

// Capacidades que un ADMIN le otorga a un EVALUADOR de forma independiente; no aplican a ADMIN ni POSTULANTE.
public enum Permiso {
    POSTULANTES_VER, POSTULANTES_EDITAR,
    BENEFICIARIOS_VER, BENEFICIARIOS_EDITAR,
    PROGRAMAS_VER, PROGRAMAS_EDITAR,
    EVALUACIONES_VER, EVALUACIONES_EDITAR,
    REPORTES_VER
}
