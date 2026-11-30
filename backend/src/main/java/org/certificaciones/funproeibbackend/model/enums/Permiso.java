package org.certificaciones.funproeibbackend.model.enums;

/**
 * Capacidades que un ADMIN puede otorgarle a una cuenta EVALUADOR de forma
 * independiente (ver UsuarioServiceImpl.permisosEfectivos). No aplican a
 * ADMIN (siempre tiene todo) ni a POSTULANTE (nunca tiene ninguno).
 */
public enum Permiso {
    POSTULANTES_VER, POSTULANTES_EDITAR,
    BENEFICIARIOS_VER, BENEFICIARIOS_EDITAR,
    PROGRAMAS_VER, PROGRAMAS_EDITAR,
    EVALUACIONES_VER, EVALUACIONES_EDITAR,
    REPORTES_VER
}
