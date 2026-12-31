package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.LecturaCarnet;
import org.certificaciones.funproeibbackend.domain.repository.LecturaCarnetRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

// Adaptador Spring Data del puerto LecturaCarnetRepository.
public interface LecturaCarnetJpaRepository extends JpaRepository<LecturaCarnet, Long>, LecturaCarnetRepository {

    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE LecturaCarnet l SET l.intentos = l.intentos + 1, l.proximoIntento = :hasta "
            + "WHERE l.idUsuario = :idUsuario AND l.estado = 'PENDIENTE' AND l.proximoIntento <= :ahora")
    int reclamar(@Param("idUsuario") Long idUsuario, @Param("ahora") LocalDateTime ahora, @Param("hasta") LocalDateTime hasta);

    @Override
    @Query("SELECT l.idUsuario FROM LecturaCarnet l WHERE l.estado = 'PENDIENTE' AND l.proximoIntento <= :ahora ORDER BY l.proximoIntento")
    List<Long> buscarPorLeer(@Param("ahora") LocalDateTime ahora);
}
