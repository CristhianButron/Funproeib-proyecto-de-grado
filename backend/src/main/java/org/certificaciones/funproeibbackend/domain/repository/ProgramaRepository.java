package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPrograma;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProgramaRepository extends RepositorioBase<Programa, Long> {

    List<Programa> findByEstado(EstadoPrograma estado);

    List<Programa> findByNombreContainingIgnoreCase(String nombre);

    List<Programa> findByFechaFinBeforeAndEstadoNot(LocalDate fecha, EstadoPrograma estado);

    // Bloquea la fila (SELECT ... FOR UPDATE) para que dos postulaciones simultáneas no cuenten cupos con el mismo número viejo.
    Optional<Programa> findByIdParaActualizar(Long id);
}
