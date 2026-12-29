package org.certificaciones.funproeibbackend.application.evaluaciones.service;

import org.certificaciones.funproeibbackend.application.evaluaciones.dto.DetalleEvaluacionRequest;
import org.certificaciones.funproeibbackend.application.evaluaciones.dto.DetalleEvaluacionResponse;
import org.certificaciones.funproeibbackend.application.evaluaciones.dto.EvaluacionRequest;
import org.certificaciones.funproeibbackend.application.evaluaciones.dto.EvaluacionResponse;
import org.certificaciones.funproeibbackend.application.evaluaciones.usecase.EvaluacionService;
import org.certificaciones.funproeibbackend.application.postulaciones.service.TransicionPostulacionService;
import org.certificaciones.funproeibbackend.application.port.UsuarioActual;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.CriterioEvaluacion;
import org.certificaciones.funproeibbackend.domain.model.DetalleEvaluacion;
import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.model.Evaluacion;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.ReqDocumento;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.CriterioEvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.DetalleEvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.EvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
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

    // Cada criterio se califica de 1 a 10; el puntaje total siempre se normaliza sobre 100 sin importar cuántos estén activos.
    private static final int PUNTAJE_MAXIMO_NORMALIZADO = 100;
    private static final int PUNTAJE_MAXIMO_POR_CRITERIO = 10;

    private final EvaluacionRepository evaluacionRepository;
    private final DetalleEvaluacionRepository detalleRepository;
    private final PostulacionRepository postulacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final CriterioEvaluacionRepository criterioRepository;
    private final ReqDocumentoRepository reqDocumentoRepository;
    private final DocumentoRepository documentoRepository;
    private final AccesoPrograma accesoPrograma;
    private final UsuarioActual usuarioActual;
    private final TransicionPostulacionService transiciones;

    @Override
    @Transactional
    public EvaluacionResponse evaluar(EvaluacionRequest request) {
        Postulacion postulacion = postulacionRepository.findByIdParaActualizar(request.getIdPostulacion())
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con id: " + request.getIdPostulacion()));
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());

        if (!postulacion.getEstado().equals(EstadoPostulacion.PENDIENTE)) {
            throw new BusinessException("Solo se pueden evaluar postulaciones en estado PENDIENTE");
        }

        if (evaluacionRepository.existsByPostulacionId(postulacion.getId())) {
            throw new BusinessException("Esta postulación ya tiene una evaluación registrada");
        }

        validarDocumentosAprobados(postulacion);

        validarCubreTodosLosCriterios(request.getDetalles());

        Usuario evaluador = evaluadorActual();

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

        transiciones.aplicar(postulacion, EstadoPostulacion.EVALUADA, "Evaluación registrada");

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

    // A diferencia de evaluar(), esto corrige una evaluación ya guardada: no exige estado PENDIENTE ni revalida documentos.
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

        Usuario evaluador = evaluadorActual();

        detalleRepository.deleteAll(detalleRepository.findByEvaluacionId(evaluacion.getId()));
        List<DetalleEvaluacion> detalles = crearDetalles(evaluacion, request.getDetalles());
        BigDecimal puntajeTotal = calcularPuntajeTotal(detalles);

        evaluacion.setEvaluador(evaluador);
        evaluacion.setObservaciones(request.getObservaciones());
        evaluacion.setPuntajeTotal(puntajeTotal);
        evaluacion = evaluacionRepository.save(evaluacion);

        return buildResponse(evaluacion, detalles);
    }

    // Firma quien tiene la sesión abierta: el cliente no puede atribuirle la evaluación a otra persona.
    private Usuario evaluadorActual() {
        return usuarioActual.id().flatMap(usuarioRepository::findById)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró al evaluador que registra la evaluación"));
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

    // PENDIENTE solo confirma que todo está cargado, no que alguien revisó los documentos.
    private void validarDocumentosAprobados(Postulacion postulacion) {
        List<ReqDocumento> obligatorios = reqDocumentoRepository.findByProgramaId(postulacion.getPrograma().getId())
                .stream().filter(ReqDocumento::getObligatorio).toList();
        List<Documento> cargados = documentoRepository.findByPostulacionId(postulacion.getId());

        boolean todosAprobados = obligatorios.stream().allMatch(req ->
                cargados.stream().anyMatch(doc -> doc.getReqDocumento().getId().equals(req.getId())
                        && doc.getEstado() == EstadoDocumento.APROBADO));

        if (!todosAprobados) {
            throw new BusinessException("No se puede evaluar: todavía no están aprobados todos los documentos obligatorios");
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

    // Normaliza sobre 100: (suma de puntajes / (criterios * 10)) * 100, sin guardar un peso por separado para cada uno.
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
