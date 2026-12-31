package org.certificaciones.funproeibbackend.application.reportes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReporteGuardadoRequest(
        @NotBlank(message = "El reporte necesita un nombre")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres") String nombre,
        boolean compartido,
        @NotNull(message = "Falta la configuración del reporte") ConfiguracionReporte configuracion) {
}
