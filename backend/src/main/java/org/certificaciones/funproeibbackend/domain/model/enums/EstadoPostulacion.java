package org.certificaciones.funproeibbackend.domain.model.enums;

import java.util.List;
import java.util.stream.Stream;

/**
 * Ciclo de vida de una postulación.
 *   Automáticas: INCOMPLETA <-> PENDIENTE (requisitos completos), PENDIENTE -> EVALUADA (se registra la evaluación),
 *                INCOMPLETA/PENDIENTE -> BLOQUEADA (lista negra).
 *   Decisiones de una persona: aceptar o rechazar una EVALUADA, rechazar una en trámite, y reabrir una ya cerrada.
 */
public enum EstadoPostulacion {
    INCOMPLETA, PENDIENTE, EVALUADA, ACEPTADA, RECHAZADA, BLOQUEADA;

    /** Cambios que puede pedir una persona; el resto solo los produce el propio sistema. */
    public List<EstadoPostulacion> decisionesPosibles() {
        return switch (this) {
            case INCOMPLETA, PENDIENTE -> List.of(RECHAZADA);
            case EVALUADA -> List.of(ACEPTADA, RECHAZADA);
            case ACEPTADA -> List.of(EVALUADA);
            case RECHAZADA, BLOQUEADA -> List.of(EVALUADA, INCOMPLETA);
        };
    }

    public boolean puedePasarA(EstadoPostulacion nuevo) {
        List<EstadoPostulacion> automaticas = switch (this) {
            case INCOMPLETA -> List.of(PENDIENTE, BLOQUEADA);
            case PENDIENTE -> List.of(INCOMPLETA, EVALUADA, BLOQUEADA);
            default -> List.of();
        };
        return Stream.concat(automaticas.stream(), decisionesPosibles().stream()).anyMatch(e -> e == nuevo);
    }

    public boolean enTramite() {
        return this == INCOMPLETA || this == PENDIENTE;
    }

    /** Rechazadas y bloqueadas liberan su cupo. */
    public boolean ocupaCupo() {
        return this != RECHAZADA && this != BLOQUEADA;
    }

    /** Hay una respuesta definitiva que comunicar al postulante. */
    public boolean esDecisionFinal() {
        return this == ACEPTADA || this == RECHAZADA;
    }
}
