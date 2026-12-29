package org.certificaciones.funproeibbackend.application.postulaciones.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoModulo;

import java.math.BigDecimal;

public record AvanceModuloRequest(
        @NotNull(message = "El estado del módulo es obligatorio") EstadoModulo estado,
        @Digits(integer = 3, fraction = 2, message = "La nota admite hasta dos decimales") BigDecimal nota,
        @Size(max = 500, message = "La evidencia no puede superar los 500 caracteres") String evidencia) {
}
