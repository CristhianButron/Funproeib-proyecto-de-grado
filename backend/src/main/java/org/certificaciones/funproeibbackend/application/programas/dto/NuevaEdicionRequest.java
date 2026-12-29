package org.certificaciones.funproeibbackend.application.programas.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

// Lo único que cambia al copiar un programa; el resto se toma del original.
@Data
public class NuevaEdicionRequest {

    @NotBlank(message = "La edición es obligatoria")
    @Size(max = 10, message = "La edición no puede superar los 10 caracteres")
    private String edicion;

    @NotNull(message = "La fecha de inicio es obligatoria")
    private LocalDate fechaInicio;

    @NotNull(message = "La fecha de fin es obligatoria")
    private LocalDate fechaFin;

    @NotNull(message = "Los cupos disponibles son obligatorios")
    @Min(value = 1, message = "Los cupos disponibles deben ser al menos 1")
    private Integer cuposDisponibles;
}
