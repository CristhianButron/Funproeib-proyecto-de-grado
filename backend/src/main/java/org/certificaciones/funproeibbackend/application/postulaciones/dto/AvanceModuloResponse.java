package org.certificaciones.funproeibbackend.application.postulaciones.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.EstadoModulo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AvanceModuloResponse(
        Long idModulo, String nombre, EstadoModulo estado, BigDecimal nota, String evidencia, String responsable, LocalDateTime fecha) {
}
