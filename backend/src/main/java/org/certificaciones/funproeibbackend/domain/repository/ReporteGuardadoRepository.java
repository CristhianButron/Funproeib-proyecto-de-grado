package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.ReporteGuardado;

import java.util.List;

public interface ReporteGuardadoRepository extends RepositorioBase<ReporteGuardado, Long> {

    /** Los propios y los que otros compartieron, por nombre. */
    List<ReporteGuardado> findVisiblesPara(Long idUsuario);
}
