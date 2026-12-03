package org.certificaciones.funproeibbackend.dto;

import org.certificaciones.funproeibbackend.model.enums.TipoPrograma;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

// Crea un programa ya finalizado (fechaFin en el pasado); ProgramaRequest/crear() lo rechaza a propósito para altas normales.
@Data
public class ImportarProgramaRequest {

    @NotBlank
    private String nombre;

    @NotNull
    private TipoPrograma tipo;

    private String edicion;

    @NotNull
    private LocalDate fechaInicio;

    @NotNull
    private LocalDate fechaFin;

    @NotNull
    private Integer cuposDisponibles;

    private String descripcion;

    private List<String> modulos;
}
