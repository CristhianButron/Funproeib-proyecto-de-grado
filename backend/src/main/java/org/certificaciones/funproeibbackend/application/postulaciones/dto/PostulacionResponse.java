package org.certificaciones.funproeibbackend.application.postulaciones.dto;

import java.util.List;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDate;

@Data
@Builder
public class PostulacionResponse {
    private Long id;
    private Long idUsuario;
    private String nombrePostulante;
    private Long idPrograma;
    private String nombrePrograma;
    private LocalDate fechaPostulacion;
    private EstadoPostulacion estado;
    // Estados a los que una persona puede moverla desde el actual: la pantalla no repite la regla.
    private List<EstadoPostulacion> decisionesPosibles;
    private EstadoAprovechamiento estadoAprovechamiento;
}