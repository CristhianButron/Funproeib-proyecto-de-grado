package org.certificaciones.funproeibbackend.application.programas.usecase;


import org.certificaciones.funproeibbackend.application.programas.dto.PreguntaRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.PreguntaResponse;
import java.util.List;

public interface PreguntaService {
    PreguntaResponse crear(PreguntaRequest request);
    List<PreguntaResponse> listarPorPrograma(Long idPrograma);
    void eliminar(Long id);
}
