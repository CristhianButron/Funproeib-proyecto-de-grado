package org.certificaciones.funproeibbackend.application.postulaciones.service;

import org.certificaciones.funproeibbackend.application.postulaciones.dto.RespuestaRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.RespuestaResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.RespuestaService;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.PreguntaPostulacion;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.RespuestaPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.PreguntaPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.RespuestaPostulacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RespuestaServiceImpl implements RespuestaService {

    private final RespuestaPostulacionRepository respuestaRepository;
    private final PostulacionRepository postulacionRepository;
    private final PreguntaPostulacionRepository preguntaRepository;
    private final PostulacionCompletitudService completitudService;
    private final AccesoPrograma accesoPrograma;

    @Override
    @Transactional
    public RespuestaResponse guardar(RespuestaRequest request) {
        Postulacion postulacion = buscarPostulacion(request.getIdPostulacion());
        PreguntaPostulacion pregunta = preguntaRepository.findById(request.getIdPregunta())
                .orElseThrow(() -> new ResourceNotFoundException("Pregunta no encontrada con id: " + request.getIdPregunta()));
        postulacion.verificarQueEsDeSuPrograma(pregunta.getPrograma());

        // upsert: si ya respondió esa pregunta, actualiza; si no, crea
        RespuestaPostulacion respuesta = respuestaRepository
                .findByPostulacionIdAndPreguntaId(postulacion.getId(), pregunta.getId())
                .orElseGet(() -> RespuestaPostulacion.builder()
                        .postulacion(postulacion).pregunta(pregunta).build());
        respuesta.setRespuesta(request.getRespuesta());

        RespuestaPostulacion guardada = respuestaRepository.save(respuesta);

        // al responder puede completarse la postulación
        completitudService.revisar(postulacion.getId());

        return mapToResponse(guardada);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RespuestaResponse> listarPorPostulacion(Long idPostulacion) {
        buscarPostulacion(idPostulacion);
        return respuestaRepository.findByPostulacionId(idPostulacion).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        RespuestaPostulacion respuesta = respuestaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Respuesta no encontrada con id: " + id));
        Long idPostulacion = respuesta.getPostulacion().getId();
        respuestaRepository.delete(respuesta);
        completitudService.revisar(idPostulacion);
    }

    private Postulacion buscarPostulacion(Long id) {
        Postulacion postulacion = postulacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con id: " + id));
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());
        return postulacion;
    }

    private RespuestaResponse mapToResponse(RespuestaPostulacion r) {
        return RespuestaResponse.builder()
                .id(r.getId())
                .idPregunta(r.getPregunta().getId())
                .enunciado(r.getPregunta().getEnunciado())
                .respuesta(r.getRespuesta())
                .build();
    }
}
