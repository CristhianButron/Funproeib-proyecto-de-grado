package org.certificaciones.funproeibbackend.application.postulaciones.dto;

import org.certificaciones.funproeibbackend.domain.model.ResumenAvance;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoModulo;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoPrograma;

import java.time.LocalDate;
import java.util.List;

// Lo que ve la propia persona de un programa en el que fue aceptada: si aprobó y qué módulos, sin notas, evidencias ni quién las registró.
public record MiProgramaResponse(Long idPostulacion, String nombrePrograma, TipoPrograma tipo, String edicion, LocalDate fechaInicio,
                                 LocalDate fechaFin, boolean finalizado, EstadoAprovechamiento resultado, ResumenAvance avance,
                                 List<MiModulo> modulos) {

    public record MiModulo(String nombre, EstadoModulo estado) {
    }
}
