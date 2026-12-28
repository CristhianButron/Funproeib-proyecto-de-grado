package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.Genero;
import org.certificaciones.funproeibbackend.domain.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoPrograma;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PostulacionRepository extends RepositorioBase<Postulacion, Long> {

    // Bloquea la fila (SELECT ... FOR UPDATE): dos decisiones simultáneas no parten del mismo estado viejo.
    Optional<Postulacion> findByIdParaActualizar(Long id);

    List<Postulacion> findByProgramaId(Long idPrograma);

    List<Postulacion> findByUsuarioId(Long idUsuario);

    List<Postulacion> findByEstado(EstadoPostulacion estado);

    List<Postulacion> findConAbandono();

    List<Postulacion> findByUsuarioCiAndEstadoIn(String ci, List<EstadoPostulacion> estados);

    Optional<Postulacion> findByUsuarioIdAndProgramaId(Long idUsuario, Long idPrograma);

    boolean existsByUsuarioIdAndProgramaId(Long idUsuario, Long idPrograma);

    long countByProgramaIdAndEstadoNotIn(Long idPrograma, List<EstadoPostulacion> estados);

    long countByProgramaId(Long idPrograma);

    long countByProgramaIdAndEstado(Long idPrograma, EstadoPostulacion estado);

    List<Object[]> contarPorPrograma(List<Long> idsProgramas);

    List<Object[]> contarPorProgramaYEstado(List<Long> idsProgramas, EstadoPostulacion estado);

    List<Postulacion> findByUsuarioIdAndEstadoAndProgramaTipo(
            Long idUsuario,
            EstadoPostulacion estado,
            TipoPrograma tipoPrograma);

    // Beneficiarios reales: ACEPTADAS en programas ya finalizados (fechaFin <= hoy); no es un filtro opcional, es la definición del reporte.
    List<Postulacion> buscarBeneficiarios(
            TipoPrograma tipoPrograma,
            Long idPrograma,
            Genero genero,
            NivelEducativo nivelEducativo,
            Long idPais,
            Long idCiudad,
            LocalDate fechaDesde,
            LocalDate fechaHasta);
}
