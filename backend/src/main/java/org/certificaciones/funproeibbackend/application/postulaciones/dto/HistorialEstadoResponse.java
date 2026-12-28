package org.certificaciones.funproeibbackend.application.postulaciones.dto;

import lombok.Builder;
import lombok.Data;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;

import java.time.LocalDateTime;

@Data
@Builder
public class HistorialEstadoResponse {
    private EstadoPostulacion estadoAnterior;
    private EstadoPostulacion estadoNuevo;
    // Null si lo hizo el sistema.
    private String nombreUsuario;
    private String motivo;
    private LocalDateTime fecha;
}
