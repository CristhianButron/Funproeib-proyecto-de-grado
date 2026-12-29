package org.certificaciones.funproeibbackend.application.programas.service;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.repository.RespuestaPostulacionRepository;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.application.programas.dto.PreguntaRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.PreguntaResponse;
import org.certificaciones.funproeibbackend.application.programas.usecase.PreguntaService;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.PreguntaPostulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.repository.PreguntaPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PreguntaServiceImpl implements PreguntaService {

    private final PreguntaPostulacionRepository preguntaRepository;
    private final RespuestaPostulacionRepository respuestaRepository;
    private final ProgramaRepository programaRepository;
    private final AccesoPrograma accesoPrograma;
    private final PostulacionCompletitudService completitudService;

    @Override
    @Transactional
    public PreguntaResponse crear(PreguntaRequest request) {
        accesoPrograma.verificarAcceso(request.getIdPrograma());
        Programa programa = programaRepository.findById(request.getIdPrograma())
                .orElseThrow(() -> new ResourceNotFoundException("Programa no encontrado con id: " + request.getIdPrograma()));

        PreguntaPostulacion pregunta = PreguntaPostulacion.builder()
                .programa(programa)
                .enunciado(request.getEnunciado())
                .orden(request.getOrden() != null ? request.getOrden() : 1)
                .tipo(request.getTipo())
                .obligatoria(request.getObligatoria())
                .opciones(request.getOpciones() == null ? new ArrayList<>()
                        : new ArrayList<>(request.getOpciones().stream().map(String::strip).toList()))
                .minimo(vacioANull(request.getMinimo()))
                .maximo(vacioANull(request.getMaximo()))
                .condicion(request.getIdPreguntaCondicion() == null ? null : buscar(request.getIdPreguntaCondicion()))
                .valorCondicion(request.getValorCondicion())
                .build();
        pregunta.validarConfiguracion();

        PreguntaPostulacion guardada = preguntaRepository.save(pregunta);
        completitudService.revisarPrograma(programa.getId());
        return mapToResponse(guardada);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PreguntaResponse> listarPorPrograma(Long idPrograma) {
        return preguntaRepository.findByProgramaIdOrderByOrdenAsc(idPrograma).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        PreguntaPostulacion pregunta = buscar(id);
        accesoPrograma.verificarAcceso(pregunta.getPrograma().getId());
        if (respuestaRepository.existsByPreguntaId(id)) {
            throw new BusinessException("No se puede eliminar: ya hay postulantes que respondieron esta pregunta");
        }
        if (preguntaRepository.existsByCondicionId(id)) {
            throw new BusinessException("No se puede eliminar: otra pregunta depende de esta. Elimina primero la otra");
        }
        preguntaRepository.delete(pregunta);
        completitudService.revisarPrograma(pregunta.getPrograma().getId());
    }

    private PreguntaPostulacion buscar(Long id) {
        return preguntaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pregunta no encontrada con id: " + id));
    }

    private static String vacioANull(String valor) {
        return valor == null || valor.isBlank() ? null : valor;
    }

    private PreguntaResponse mapToResponse(PreguntaPostulacion p) {
        return PreguntaResponse.builder()
                .id(p.getId())
                .idPrograma(p.getPrograma().getId())
                .enunciado(p.getEnunciado())
                .orden(p.getOrden())
                .tipo(p.getTipo())
                .obligatoria(p.getObligatoria())
                .opciones(List.copyOf(p.getOpciones()))
                .minimo(p.getMinimo())
                .maximo(p.getMaximo())
                .idPreguntaCondicion(p.getCondicion() == null ? null : p.getCondicion().getId())
                .valorCondicion(p.getValorCondicion())
                .build();
    }
}
