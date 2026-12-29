package org.certificaciones.funproeibbackend.application.programas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// id vacío = módulo nuevo; con id se conserva el mismo registro aunque cambie de nombre o de lugar en la lista.
public record ModuloDto(
        Long id,
        @NotBlank(message = "El módulo necesita un nombre")
        @Size(max = 255, message = "El nombre del módulo no puede superar los 255 caracteres") String nombre) {
}
