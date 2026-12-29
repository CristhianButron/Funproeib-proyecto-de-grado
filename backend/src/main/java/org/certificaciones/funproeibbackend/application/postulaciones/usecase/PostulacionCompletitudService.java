package org.certificaciones.funproeibbackend.application.postulaciones.usecase;

import org.certificaciones.funproeibbackend.domain.model.Postulacion;

import java.util.List;

public interface PostulacionCompletitudService {
    /** Documentos y preguntas obligatorios que le faltan, con el nombre que ve el postulante. */
    List<String> faltantes(Postulacion postulacion);

    // Mueve la postulación entre INCOMPLETA y PENDIENTE según documentos/preguntas; no toca las ya decididas.
    void revisar(Long idPostulacion);

    /** Tras cambiar los requisitos o preguntas de un programa, recalcula sus postulaciones en trámite. */
    void revisarPrograma(Long idPrograma);
}
