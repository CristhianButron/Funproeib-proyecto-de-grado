package org.certificaciones.funproeibbackend.application.postulaciones.service;

import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.PreguntaPostulacion;
import org.certificaciones.funproeibbackend.domain.model.ReqDocumento;
import org.certificaciones.funproeibbackend.domain.model.RespuestaPostulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.PreguntaPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.RespuestaPostulacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PostulacionCompletitudServiceImpl implements PostulacionCompletitudService {

    private final PostulacionRepository postulacionRepository;
    private final ReqDocumentoRepository reqDocumentoRepository;
    private final DocumentoRepository documentoRepository;
    private final PreguntaPostulacionRepository preguntaRepository;
    private final RespuestaPostulacionRepository respuestaRepository;
    private final TransicionPostulacionService transiciones;

    @Override
    @Transactional
    public void revisarPrograma(Long idPrograma) {
        postulacionRepository.findByProgramaId(idPrograma).stream()
                .filter(p -> p.getEstado().enTramite())
                .forEach(p -> revisar(p.getId()));
    }

    @Override
    @Transactional
    public void revisar(Long idPostulacion) {
        Postulacion postulacion = postulacionRepository.findById(idPostulacion).orElse(null);
        if (postulacion == null) {
            return;
        }
        // Una decisión ya tomada no se reabre: solo se recalcula mientras sigue en trámite (INCOMPLETA o PENDIENTE).
        if (!postulacion.getEstado().enTramite()) {
            return;
        }

        Long idPrograma = postulacion.getPrograma().getId();

        // 1) Todos los documentos obligatorios deben estar cargados
        List<ReqDocumento> obligatorios = reqDocumentoRepository.findByProgramaId(idPrograma)
                .stream().filter(ReqDocumento::getObligatorio).toList();
        List<Documento> cargados = documentoRepository.findByPostulacionId(idPostulacion);
        boolean docsCompletos = obligatorios.stream().allMatch(req ->
                cargados.stream().anyMatch(doc -> doc.getReqDocumento().getId().equals(req.getId())));

        // 2) Las preguntas obligatorias que le corresponden según sus respuestas deben estar respondidas
        List<PreguntaPostulacion> preguntas = preguntaRepository.findByProgramaIdOrderByOrdenAsc(idPrograma);
        Map<Long, String> respuestas = RespuestaPostulacion.porPregunta(respuestaRepository.findByPostulacionId(idPostulacion));
        boolean preguntasRespondidas = preguntas.stream()
                .filter(p -> p.getObligatoria() && p.aplica(respuestas))
                .allMatch(p -> respuestas.containsKey(p.getId()));

        if (docsCompletos && preguntasRespondidas) {
            if (postulacion.getEstado() != EstadoPostulacion.PENDIENTE) {
                transiciones.aplicar(postulacion, EstadoPostulacion.PENDIENTE, "Requisitos y preguntas completos");
            }
        } else if (postulacion.getEstado() != EstadoPostulacion.INCOMPLETA) {
            // Se eliminó algo que hacía falta: vuelve a INCOMPLETA hasta que se complete de nuevo.
            transiciones.aplicar(postulacion, EstadoPostulacion.INCOMPLETA, "Falta un requisito o una respuesta");
        }
    }
}
