package org.certificaciones.funproeibbackend.service;

public interface PostulacionCompletitudService {
    // Mueve la postulación entre INCOMPLETA y PENDIENTE según documentos/preguntas; no toca las ya decididas.
    void revisar(Long idPostulacion);
}
