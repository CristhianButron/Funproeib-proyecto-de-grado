package org.certificaciones.funproeibbackend.application.evaluaciones.service;

import org.certificaciones.funproeibbackend.application.evaluaciones.dto.CriterioEvaluacionRequest;
import org.certificaciones.funproeibbackend.application.evaluaciones.dto.CriterioEvaluacionResponse;
import org.certificaciones.funproeibbackend.application.evaluaciones.usecase.CriterioEvaluacionService;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.CriterioEvaluacion;
import org.certificaciones.funproeibbackend.domain.repository.CriterioEvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.DetalleEvaluacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CriterioEvaluacionServiceImpl implements CriterioEvaluacionService {

    private final CriterioEvaluacionRepository criterioRepository;
    private final DetalleEvaluacionRepository detalleEvaluacionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CriterioEvaluacionResponse> listarTodos() {
        return criterioRepository.findAllByOrderByOrdenAsc().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CriterioEvaluacionResponse> listarActivos() {
        return criterioRepository.findByActivoTrueOrderByOrdenAsc().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public CriterioEvaluacionResponse crear(CriterioEvaluacionRequest request) {
        if (criterioRepository.existsByNombreCriterioIgnoreCase(request.getNombreCriterio())) {
            throw new BusinessException("Ya existe un criterio con ese nombre");
        }

        int siguienteOrden = criterioRepository.findFirstByOrderByOrdenDesc()
                .map(c -> c.getOrden() + 1)
                .orElse(1);

        CriterioEvaluacion criterio = CriterioEvaluacion.builder()
                .orden(siguienteOrden)
                .nombreCriterio(request.getNombreCriterio())
                .descripcion(request.getDescripcion())
                .activo(true)
                .build();

        return mapToResponse(criterioRepository.save(criterio));
    }

    @Override
    @Transactional
    public CriterioEvaluacionResponse actualizar(Long id, CriterioEvaluacionRequest request) {
        CriterioEvaluacion criterio = buscarCriterio(id);

        if (!criterio.getNombreCriterio().equalsIgnoreCase(request.getNombreCriterio())
                && criterioRepository.existsByNombreCriterioIgnoreCase(request.getNombreCriterio())) {
            throw new BusinessException("Ya existe un criterio con ese nombre");
        }

        criterio.setNombreCriterio(request.getNombreCriterio());
        criterio.setDescripcion(request.getDescripcion());

        criterioRepository.save(criterio);
        return mapToResponse(criterio);
    }

    @Override
    @Transactional
    public CriterioEvaluacionResponse cambiarActivo(Long id, boolean activo) {
        CriterioEvaluacion criterio = buscarCriterio(id);

        if (!activo && Boolean.TRUE.equals(criterio.getActivo()) && criterioRepository.countByActivoTrue() <= 1) {
            throw new BusinessException("Debe haber al menos un criterio de evaluación activo");
        }

        criterio.setActivo(activo);
        criterioRepository.save(criterio);
        return mapToResponse(criterio);
    }

    // A diferencia de cambiarActivo(false), esto borra del todo: solo vale si nunca se usó para calificar a nadie.
    @Override
    @Transactional
    public void eliminar(Long id) {
        CriterioEvaluacion criterio = buscarCriterio(id);
        if (detalleEvaluacionRepository.existsByCriterioId(id)) {
            throw new BusinessException("No se puede eliminar: ya se usó en evaluaciones registradas. Desactívalo en su lugar.");
        }
        if (Boolean.TRUE.equals(criterio.getActivo()) && criterioRepository.countByActivoTrue() <= 1) {
            throw new BusinessException("Debe haber al menos un criterio de evaluación activo");
        }
        criterioRepository.delete(criterio);
    }

    private CriterioEvaluacion buscarCriterio(Long id) {
        return criterioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Criterio de evaluación no encontrado con id: " + id));
    }

    private CriterioEvaluacionResponse mapToResponse(CriterioEvaluacion c) {
        return CriterioEvaluacionResponse.builder()
                .id(c.getId())
                .orden(c.getOrden())
                .nombreCriterio(c.getNombreCriterio())
                .descripcion(c.getDescripcion())
                .activo(c.getActivo())
                .build();
    }
}
