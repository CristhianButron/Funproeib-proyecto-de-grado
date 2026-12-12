package org.certificaciones.funproeibbackend.application.postulaciones.usecase;


import org.certificaciones.funproeibbackend.application.postulaciones.dto.RespuestaRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.RespuestaResponse;
import java.util.List;

public interface RespuestaService {
    RespuestaResponse guardar(RespuestaRequest request);
    List<RespuestaResponse> listarPorPostulacion(Long idPostulacion);
    void eliminar(Long id);
}
