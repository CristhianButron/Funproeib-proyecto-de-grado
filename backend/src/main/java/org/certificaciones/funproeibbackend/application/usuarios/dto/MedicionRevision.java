package org.certificaciones.funproeibbackend.application.usuarios.dto;

import org.certificaciones.funproeibbackend.domain.model.TiempoRevision;
import org.certificaciones.funproeibbackend.domain.model.enums.DecisionIdentidad;

import java.time.LocalDateTime;
import java.util.Optional;

/** Lo que midió la pantalla de revisión; segundos null = no se midió. */
public record MedicionRevision(Integer segundos, boolean conOcr) {

    // Más de una hora es una pestaña olvidada, no una revisión.
    private static final int MAXIMO_SEGUNDOS = 3600;

    /** Vacío si no se midió o si el tiempo no es creíble. */
    public Optional<TiempoRevision> aTiempo(DecisionIdentidad decision) {
        return segundos == null || segundos <= 0 || segundos > MAXIMO_SEGUNDOS ? Optional.empty()
                : Optional.of(TiempoRevision.builder().fecha(LocalDateTime.now()).segundos(segundos).conOcr(conOcr).decision(decision).build());
    }
}
