package org.certificaciones.funproeibbackend.application.documentos.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;

import java.time.LocalDate;
import java.util.List;

/** Todos los documentos de una persona, agrupados por cada programa al que postuló. */
public record ExpedienteResponse(Long idUsuario, String nombreCompleto, String ci, List<Postulacion> postulaciones) {

    public record Postulacion(Long idPostulacion, String nombrePrograma, String edicion, LocalDate fechaPostulacion,
                              EstadoPostulacion estado, List<DocumentoResponse> documentos) {
    }
}
