package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.CorreoSaliente;
import org.certificaciones.funproeibbackend.domain.model.Pagina;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCorreo;
import org.certificaciones.funproeibbackend.domain.repository.CorreoSalienteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

// Adaptador Spring Data del puerto CorreoSalienteRepository.
public interface CorreoSalienteJpaRepository extends JpaRepository<CorreoSaliente, Long>, CorreoSalienteRepository {

    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE CorreoSaliente c SET c.estado = 'ENVIANDO', c.intentos = c.intentos + 1, c.ultimoIntento = :ahora "
            + "WHERE c.id = :id AND c.estado = 'PENDIENTE'")
    int reclamar(@Param("id") Long id, @Param("ahora") LocalDateTime ahora);

    @Override
    @Modifying(flushAutomatically = true)
    @Query("UPDATE CorreoSaliente c SET c.estado = 'REEMPLAZADO', c.cuerpo = null, c.proximoIntento = null "
            + "WHERE c.destinatario = :destinatario AND c.grupo = :grupo AND c.estado = 'PENDIENTE'")
    void reemplazarPendientes(@Param("destinatario") String destinatario, @Param("grupo") String grupo);

    @Override
    @Modifying(flushAutomatically = true)
    @Query("UPDATE CorreoSaliente c SET c.cuerpo = null WHERE c.estado = 'FALLIDO' AND c.cuerpo IS NOT NULL AND c.vence <= :ahora")
    void limpiarVencidos(@Param("ahora") LocalDateTime ahora);

    @Query("SELECT c.id FROM CorreoSaliente c WHERE c.estado = 'PENDIENTE' AND c.proximoIntento <= :ahora ORDER BY c.proximoIntento, c.id")
    List<Long> idsPorEnviar(@Param("ahora") LocalDateTime ahora, Pageable pageable);

    @Override
    default List<Long> buscarPorEnviar(LocalDateTime ahora, int maximo) {
        return idsPorEnviar(ahora, PageRequest.of(0, maximo));
    }

    @Query("SELECT c FROM CorreoSaliente c WHERE (:estado IS NULL OR c.estado = :estado) ORDER BY c.id DESC")
    Page<CorreoSaliente> buscarPagina(@Param("estado") EstadoCorreo estado, Pageable pageable);

    @Override
    default Pagina<CorreoSaliente> buscarPaginado(EstadoCorreo estado, int pagina, int tamano) {
        Page<CorreoSaliente> page = buscarPagina(estado, PageRequest.of(pagina, tamano));
        return new Pagina<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Override
    @Query("SELECT c.estado, COUNT(c) FROM CorreoSaliente c GROUP BY c.estado")
    List<Object[]> contarPorEstado();
}
