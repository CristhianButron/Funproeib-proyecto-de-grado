package org.certificaciones.funproeibbackend.application.postulaciones.service;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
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
import java.util.Map;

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
        verificarQueSigueEnTramite(postulacion);
        if (!pregunta.aplica(RespuestaPostulacion.porPregunta(respuestaRepository.findByPostulacionId(postulacion.getId())))) {
            throw new BusinessException("Esta pregunta no corresponde según tus otras respuestas");
        }
        String valor = pregunta.normalizar(request.getRespuesta());

        // upsert: si ya respondió esa pregunta, actualiza; si no, crea
        RespuestaPostulacion respuesta = respuestaRepository
                .findByPostulacionIdAndPreguntaId(postulacion.getId(), pregunta.getId())
                .orElseGet(() -> RespuestaPostulacion.builder()
                        .postulacion(postulacion).pregunta(pregunta).build());
        respuesta.setRespuesta(valor);

        RespuestaPostulacion guardada = respuestaRepository.save(respuesta);

        // al responder puede completarse la postulación
        completitudService.revisar(postulacion.getId());

        return mapToResponse(guardada);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RespuestaResponse> listarPorPostulacion(Long idPostulacion) {
        buscarPostulacion(idPostulacion);
        List<RespuestaPostulacion> respuestas = respuestaRepository.findByPostulacionId(idPostulacion);
        // Una respuesta que dejó de aplicar se conserva (vuelve si se corrige la condición), pero no se muestra.
        Map<Long, String> porPregunta = RespuestaPostulacion.porPregunta(respuestas);
        return respuestas.stream()
                .filter(r -> r.getPregunta().aplica(porPregunta))
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        RespuestaPostulacion respuesta = respuestaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Respuesta no encontrada con id: " + id));
        verificarQueSigueEnTramite(respuesta.getPostulacion());
        Long idPostulacion = respuesta.getPostulacion().getId();
        respuestaRepository.delete(respuesta);
        completitudService.revisar(idPostulacion);
    }

    // Lo que se evaluó o decidió no puede cambiar después: esas respuestas son el respaldo de la calificación.
    private void verificarQueSigueEnTramite(Postulacion postulacion) {
        if (!postulacion.getEstado().enTramite()) {
            throw new BusinessException("Ya no se pueden cambiar las respuestas: la postulación está " + postulacion.getEstado());
        }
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
                .tipo(r.getPregunta().getTipo())
                .respuesta(r.getRespuesta())
                .build();
    }
}
