package org.certificaciones.funproeibbackend.application.reportes.usecase;

import org.certificaciones.funproeibbackend.application.reportes.dto.ReporteGuardadoRequest;
import org.certificaciones.funproeibbackend.application.reportes.dto.ReporteGuardadoResponse;

import java.util.List;

public interface ReporteGuardadoService {

    /** Los propios y los compartidos por otros. */
    List<ReporteGuardadoResponse> listar();

    ReporteGuardadoResponse crear(ReporteGuardadoRequest request);

    ReporteGuardadoResponse actualizar(Long id, ReporteGuardadoRequest request);

    void eliminar(Long id);
}
