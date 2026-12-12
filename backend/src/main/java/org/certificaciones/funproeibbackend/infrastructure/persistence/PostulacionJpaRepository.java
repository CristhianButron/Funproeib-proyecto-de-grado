package org.certificaciones.funproeibbackend.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.Genero;
import org.certificaciones.funproeibbackend.domain.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoPrograma;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

// Adaptador Spring Data del puerto PostulacionRepository.
public interface PostulacionJpaRepository extends JpaRepository<Postulacion, Long>, PostulacionRepository {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Postulacion p WHERE p.id = :id")
    Optional<Postulacion> findByIdParaActualizar(@Param("id") Long id);

    // JOIN FETCH usuario+programa para evitar N+1: mapToResponse siempre lee ambos (LAZY).
    @Override
    @Query("SELECT p FROM Postulacion p JOIN FETCH p.usuario JOIN FETCH p.programa WHERE p.programa.id = :idPrograma")
    List<Postulacion> findByProgramaId(@Param("idPrograma") Long idPrograma);

    @Override
    @Query("SELECT p FROM Postulacion p JOIN FETCH p.usuario JOIN FETCH p.programa WHERE p.usuario.id = :idUsuario")
    List<Postulacion> findByUsuarioId(@Param("idUsuario") Long idUsuario);

    @Override
    @Query("SELECT p FROM Postulacion p JOIN FETCH p.usuario JOIN FETCH p.programa WHERE p.estado = :estado")
    List<Postulacion> findByEstado(@Param("estado") EstadoPostulacion estado);

    @Override
    @Query("SELECT p FROM Postulacion p JOIN FETCH p.usuario u JOIN FETCH p.programa pr " +
            "WHERE p.estadoAprovechamiento = 'ABANDONO'")
    List<Postulacion> findConAbandono();

    @Override
    @Query("SELECT p FROM Postulacion p WHERE p.usuario.ci = :ci AND p.estado IN :estados")
    List<Postulacion> findByUsuarioCiAndEstadoIn(@Param("ci") String ci, @Param("estados") List<EstadoPostulacion> estados);

    // Versión en lote de las dos de arriba: una sola consulta agrupada en vez de 2 por programa (N+1).
    @Override
    @Query("SELECT p.programa.id, COUNT(p) FROM Postulacion p WHERE p.programa.id IN :idsProgramas GROUP BY p.programa.id")
    List<Object[]> contarPorPrograma(@Param("idsProgramas") List<Long> idsProgramas);

    @Override
    @Query("SELECT p.programa.id, COUNT(p) FROM Postulacion p WHERE p.programa.id IN :idsProgramas AND p.estado = :estado GROUP BY p.programa.id")
    List<Object[]> contarPorProgramaYEstado(@Param("idsProgramas") List<Long> idsProgramas, @Param("estado") EstadoPostulacion estado);

    @Override
    @Query("SELECT p FROM Postulacion p " +
            "JOIN FETCH p.programa pr " +
            "WHERE p.usuario.id = :idUsuario " +
            "AND p.estado = :estado " +
            "AND pr.tipo = :tipoPrograma")
    List<Postulacion> findByUsuarioIdAndEstadoAndProgramaTipo(
            @Param("idUsuario") Long idUsuario,
            @Param("estado") EstadoPostulacion estado,
            @Param("tipoPrograma") TipoPrograma tipoPrograma);

    // Beneficiarios reales: ACEPTADAS en programas ya finalizados (fechaFin <= hoy); no es un filtro opcional, es la definición del reporte.
    @Override
    @Query("SELECT p FROM Postulacion p " +
            "JOIN FETCH p.usuario u " +
            "JOIN FETCH p.programa pr " +
            "LEFT JOIN u.ciudad c " +
            "LEFT JOIN c.pais pa " +
            "WHERE p.estado = org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion.ACEPTADA " +
            "AND pr.fechaFin <= CURRENT_DATE " +
            "AND (:tipoPrograma IS NULL OR pr.tipo = :tipoPrograma) " +
            "AND (:idPrograma IS NULL OR pr.id = :idPrograma) " +
            "AND (:genero IS NULL OR u.genero = :genero) " +
            "AND (:nivelEducativo IS NULL OR u.nivelEducativo = :nivelEducativo) " +
            "AND (:idPais IS NULL OR pa.id = :idPais) " +
            "AND (:idCiudad IS NULL OR c.id = :idCiudad) " +
            "AND pr.fechaFin >= COALESCE(:fechaDesde, pr.fechaFin) " +
            "AND pr.fechaFin <= COALESCE(:fechaHasta, pr.fechaFin) " +
            "ORDER BY pr.fechaFin DESC")
    List<Postulacion> buscarBeneficiarios(
            @Param("tipoPrograma") TipoPrograma tipoPrograma,
            @Param("idPrograma") Long idPrograma,
            @Param("genero") Genero genero,
            @Param("nivelEducativo") NivelEducativo nivelEducativo,
            @Param("idPais") Long idPais,
            @Param("idCiudad") Long idCiudad,
            @Param("fechaDesde") LocalDate fechaDesde,
            @Param("fechaHasta") LocalDate fechaHasta);
}
