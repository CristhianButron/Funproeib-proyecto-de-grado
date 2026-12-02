package org.certificaciones.funproeibbackend.service.impl;

import org.certificaciones.funproeibbackend.dto.DetalleEvaluacionRequest;
import org.certificaciones.funproeibbackend.dto.DetalleEvaluacionResponse;
import org.certificaciones.funproeibbackend.dto.EvaluacionRequest;
import org.certificaciones.funproeibbackend.dto.EvaluacionResponse;
import org.certificaciones.funproeibbackend.exception.BusinessException;
import org.certificaciones.funproeibbackend.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.model.CriterioEvaluacion;
import org.certificaciones.funproeibbackend.model.DetalleEvaluacion;
import org.certificaciones.funproeibbackend.model.Documento;
import org.certificaciones.funproeibbackend.model.Evaluacion;
import org.certificaciones.funproeibbackend.model.Postulacion;
import org.certificaciones.funproeibbackend.model.ReqDocumento;
import org.certificaciones.funproeibbackend.model.Usuario;
import org.certificaciones.funproeibbackend.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.repository.CriterioEvaluacionRepository;
import org.certificaciones.funproeibbackend.repository.DetalleEvaluacionRepository;
import org.certificaciones.funproeibbackend.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.repository.EvaluacionRepository;
import org.certificaciones.funproeibbackend.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.security.AccesoProgramaService;
import org.certificaciones.funproeibbackend.service.EvaluacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EvaluacionServiceImpl implements EvaluacionService {

    // Cada criterio se califica de 1 a 10, pero el puntaje total de la
    // evaluación siempre se normaliza sobre 100, sin importar cuántos
    // criterios estén activos (5 criterios -> 20 c/u, 6 -> 16.67 c/u, etc.).
    private static final int PUNTAJE_MAXIMO_NORMALIZADO = 100;
    private static final int PUNTAJE_MAXIMO_POR_CRITERIO = 10;

    private final EvaluacionRepository evaluacionRepository;
    private final DetalleEvaluacionRepository detalleRepository;
    private final PostulacionRepository postulacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final CriterioEvaluacionRepository criterioRepository;
    private final ReqDocumentoRepository reqDocumentoRepository;
    private final DocumentoRepository documentoRepository;
    private final AccesoProgramaService accesoPrograma;

    @Override
    @Transactional
    public EvaluacionResponse evaluar(EvaluacionRequest request) {
        Postulacion postulacion = postulacionRepository.findById(request.getIdPostulacion())
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con id: " + request.getIdPostulacion()));
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());

        if (!postulacion.getEstado().equals(EstadoPostulacion.PENDIENTE)) {
            throw new BusinessException("Solo se pueden evaluar postulaciones en estado PENDIENTE");
        }

        if (evaluacionRepository.existsByPostulacionId(postulacion.getId())) {
            throw new BusinessException("Esta postulación ya tiene una evaluación registrada");
        }

        validarDocumentosVerificados(postulacion);

        validarCubreTodosLosCriterios(request.getDetalles());

        Usuario evaluador = usuarioRepository.findById(request.getIdEvaluador())
                .orElseThrow(() -> new ResourceNotFoundException("Evaluador no encontrado con id: " + request.getIdEvaluador()));

        Evaluacion evaluacion = Evaluacion.builder()
                .postulacion(postulacion)
                .evaluador(evaluador)
                .fechaEvaluacion(LocalDate.now())
                .observaciones(request.getObservaciones())
                .build();

        evaluacion = evaluacionRepository.save(evaluacion);

        List<DetalleEvaluacion> detalles = crearDetalles(evaluacion, request.getDetalles());
        BigDecimal puntajeTotal = calcularPuntajeTotal(detalles);

        evaluacion.setPuntajeTotal(puntajeTotal);
        evaluacion = evaluacionRepository.save(evaluacion);

        // actualizar estado de la postulación a EVALUADA
        postulacion.setEstado(EstadoPostulacion.EVALUADA);
        postulacionRepository.save(postulacion);

        return buildResponse(evaluacion, detalles);
    }

    @Override
    @Transactional(readOnly = true)
    public EvaluacionResponse obtenerPorPostulacion(Long idPostulacion) {
        Evaluacion evaluacion = evaluacionRepository.findByPostulacionId(idPostulacion)
                .orElseThrow(() -> new ResourceNotFoundException("No existe evaluación para la postulación con id: " + idPostulacion));
        accesoPrograma.verificarAcceso(evaluacion.getPostulacion().getPrograma().getId());

        List<DetalleEvaluacion> detalles = detalleRepository.findByEvaluacionId(evaluacion.getId());
        return buildResponse(evaluacion, detalles);
    }

    // A diferencia de evaluar() (que crea la evaluación una sola vez y exige
    // PENDIENTE), esto corrige una evaluación ya guardada: puntajes mal
    // cargados, una observación incompleta, etc. Por eso no pasa por
    // validarDocumentosVerificados ni exige un estado en particular más allá
    // de que ya haya pasado por una evaluación -aunque después se haya
    // aceptado o rechazado la postulación, igual se puede corregir-.
    @Override
    @Transactional
    public EvaluacionResponse actualizar(Long idPostulacion, EvaluacionRequest request) {
        Postulacion postulacion = postulacionRepository.findById(idPostulacion)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con id: " + idPostulacion));
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());

        if (postulacion.getEstado() == EstadoPostulacion.PENDIENTE
                || postulacion.getEstado() == EstadoPostulacion.INCOMPLETA
                || postulacion.getEstado() == EstadoPostulacion.BLOQUEADA) {
            throw new BusinessException("Solo se puede editar la evaluación de una postulación ya evaluada, aceptada o rechazada");
        }

        Evaluacion evaluacion = evaluacionRepository.findByPostulacionId(idPostulacion)
                .orElseThrow(() -> new BusinessException("Esta postulación todavía no tiene una evaluación registrada"));

        validarCubreTodosLosCriterios(request.getDetalles());

        Usuario evaluador = usuarioRepository.findById(request.getIdEvaluador())
                .orElseThrow(() -> new ResourceNotFoundException("Evaluador no encontrado con id: " + request.getIdEvaluador()));

        detalleRepository.deleteAll(detalleRepository.findByEvaluacionId(evaluacion.getId()));
        List<DetalleEvaluacion> detalles = crearDetalles(evaluacion, request.getDetalles());
        BigDecimal puntajeTotal = calcularPuntajeTotal(detalles);

        evaluacion.setEvaluador(evaluador);
        evaluacion.setObservaciones(request.getObservaciones());
        evaluacion.setPuntajeTotal(puntajeTotal);
        evaluacion = evaluacionRepository.save(evaluacion);

        return buildResponse(evaluacion, detalles);
    }

    private List<DetalleEvaluacion> crearDetalles(Evaluacion evaluacion, List<DetalleEvaluacionRequest> requestDetalles) {
        List<DetalleEvaluacion> detalles = requestDetalles.stream().map(d -> {
            CriterioEvaluacion criterio = criterioRepository.findById(d.getIdCriterio())
                    .orElseThrow(() -> new ResourceNotFoundException("Criterio no encontrado con id: " + d.getIdCriterio()));
            return DetalleEvaluacion.builder()
                    .evaluacion(evaluacion)
                    .criterio(criterio)
                    .puntaje(d.getPuntaje())
                    .build();
        }).toList();

        return detalleRepository.saveAll(detalles);
    }

    // La carga de documentos ya pasa sola la postulación a PENDIENTE (ver
    // PostulacionCompletitudService), pero eso solo confirma que está todo
    // cargado, no que un administrador lo revisó. Sin esto, el evaluador
    // podía calificar en base a documentos que nadie verificó todavía.
    private void validarDocumentosVerificados(Postulacion postulacion) {
        List<ReqDocumento> obligatorios = reqDocumentoRepository.findByProgramaId(postulacion.getPrograma().getId())
                .stream().filter(ReqDocumento::getObligatorio).toList();
        List<Documento> cargados = documentoRepository.findByPostulacionId(postulacion.getId());

        boolean todosVerificados = obligatorios.stream().allMatch(req ->
                cargados.stream().anyMatch(doc -> doc.getReqDocumento().getId().equals(req.getId())
                        && Boolean.TRUE.equals(doc.getVerificado())));

        if (!todosVerificados) {
            throw new BusinessException("No se puede evaluar: un administrador todavía no verificó todos los documentos obligatorios");
        }
    }

    private void validarCubreTodosLosCriterios(List<DetalleEvaluacionRequest> detalles) {
        Set<Long> idsEsperados = criterioRepository.findByActivoTrueOrderByOrdenAsc().stream()
                .map(CriterioEvaluacion::getId)
                .collect(Collectors.toSet());

        Set<Long> idsRecibidos = detalles.stream()
                .map(DetalleEvaluacionRequest::getIdCriterio)
                .collect(Collectors.toSet());

        if (idsRecibidos.size() != detalles.size()) {
            throw new BusinessException("No se puede calificar el mismo criterio más de una vez");
        }

        if (!idsRecibidos.equals(idsEsperados)) {
            throw new BusinessException("Debes calificar los " + idsEsperados.size() + " criterios de evaluación activos, ni más ni menos");
        }
    }

    /**
     * Cada criterio se califica de 1 a 10, pero el resultado se normaliza
     * siempre sobre 100: (suma de puntajes / (cantidad de criterios * 10)) *
     * 100. Así, si hay 5 criterios cada uno vale hasta 20 puntos, y si hay 6
     * cada uno vale hasta 16.67, sin tener que tocar esta fórmula ni guardar
     * un peso por separado para cada criterio.
     */
    private BigDecimal calcularPuntajeTotal(List<DetalleEvaluacion> detalles) {
        BigDecimal sumaPuntajes = detalles.stream()
                .map(d -> BigDecimal.valueOf(d.getPuntaje()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal puntajeMaximoCrudo = BigDecimal.valueOf((long) detalles.size() * PUNTAJE_MAXIMO_POR_CRITERIO);

        return sumaPuntajes
                .multiply(BigDecimal.valueOf(PUNTAJE_MAXIMO_NORMALIZADO))
                .divide(puntajeMaximoCrudo, 2, RoundingMode.HALF_UP);
    }

    private EvaluacionResponse buildResponse(Evaluacion ev, List<DetalleEvaluacion> detalles) {
        List<DetalleEvaluacionResponse> detalleResponses = detalles.stream()
                .map(d -> DetalleEvaluacionResponse.builder()
                        .id(d.getId())
                        .idCriterio(d.getCriterio().getId())
                        .nombreCriterio(d.getCriterio().getNombreCriterio())
                        .puntaje(d.getPuntaje())
                        .build())
                .toList();

        return EvaluacionResponse.builder()
                .id(ev.getId())
                .idPostulacion(ev.getPostulacion().getId())
                .nombrePostulante(ev.getPostulacion().getUsuario().getNombreCompleto())
                .idEvaluador(ev.getEvaluador().getId())
                .nombreEvaluador(ev.getEvaluador().getNombreCompleto())
                .fechaEvaluacion(ev.getFechaEvaluacion())
                .puntajeTotal(ev.getPuntajeTotal())
                .puntajeMaximo(PUNTAJE_MAXIMO_NORMALIZADO)
                .observaciones(ev.getObservaciones())
                .detalles(detalleResponses)
                .build();
    }
}
