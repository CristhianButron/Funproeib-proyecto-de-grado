package org.certificaciones.funproeibbackend.application.postulaciones.usecase;

public interface PostulacionCompletitudService {
    // Mueve la postulación entre INCOMPLETA y PENDIENTE según documentos/preguntas; no toca las ya decididas.
    void revisar(Long idPostulacion);

    /** Tras cambiar los requisitos o preguntas de un programa, recalcula sus postulaciones en trámite. */
    void revisarPrograma(Long idPrograma);
}
