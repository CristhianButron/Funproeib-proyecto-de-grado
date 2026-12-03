package org.certificaciones.funproeibbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

// Corrige el aprovechamiento de un postulante ya importado (p. ej. al recibir la lista de certificación de un taller cerrado).
@Data
public class ActualizarAprovechamientoItem {

    @NotBlank
    private String correo;

    @NotNull
    private Long idPrograma;

    @NotBlank
    private String estadoAprovechamiento;
}
