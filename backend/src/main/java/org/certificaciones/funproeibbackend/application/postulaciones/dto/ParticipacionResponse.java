package org.certificaciones.funproeibbackend.application.postulaciones.dto;

import org.certificaciones.funproeibbackend.domain.model.ResumenAvance;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoPrograma;

import java.time.LocalDate;

// Un programa en el que la persona fue aceptada, con su avance y su resultado final.
public record ParticipacionResponse(
        Long idPostulacion, Long idUsuario, String nombrePrograma, TipoPrograma tipo, String edicion, LocalDate fechaInicio, LocalDate fechaFin,
        EstadoAprovechamiento estadoAprovechamiento, ResumenAvance resumen) {
}
