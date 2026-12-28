package org.certificaciones.funproeibbackend.application.postulaciones.usecase;

import org.certificaciones.funproeibbackend.application.postulaciones.dto.HistorialEstadoResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.PostulacionRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.PostulacionResponse;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;

import java.util.List;

public interface PostulacionService {
    PostulacionResponse crear(PostulacionRequest request);
    PostulacionResponse obtenerPorId(Long id);
    List<PostulacionResponse> listarPorPrograma(Long idPrograma);
    List<PostulacionResponse> listarPorUsuario(Long idUsuario);
    List<PostulacionResponse> listarPorEstado(EstadoPostulacion estado);
    PostulacionResponse cambiarEstado(Long id, EstadoPostulacion nuevoEstado, String motivo);
    List<HistorialEstadoResponse> listarHistorial(Long id);
    PostulacionResponse registrarAprovechamiento(Long id, EstadoAprovechamiento estadoAprovechamiento);
}
