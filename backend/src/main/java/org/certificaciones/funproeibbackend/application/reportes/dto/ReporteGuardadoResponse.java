package org.certificaciones.funproeibbackend.application.reportes.dto;

import java.time.LocalDateTime;

public record ReporteGuardadoResponse(Long id, String nombre, boolean compartido, String autor, boolean puedeModificarse,
                                      LocalDateTime actualizado, ConfiguracionReporte configuracion) {
}
