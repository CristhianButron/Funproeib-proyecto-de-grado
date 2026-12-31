package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.LecturaCarnet;

import java.time.LocalDateTime;
import java.util.List;

public interface LecturaCarnetRepository extends RepositorioBase<LecturaCarnet, Long> {

    /** Suma un intento y la aparta hasta la hora indicada, en una sola sentencia: de dos procesos a la vez, solo uno recibe 1. */
    int reclamar(Long idUsuario, LocalDateTime ahora, LocalDateTime hasta);

    /** Cuentas cuya lectura ya toca, de la más antigua a la más nueva. */
    List<Long> buscarPorLeer(LocalDateTime ahora);

    void deleteByIdUsuario(Long idUsuario);
}
