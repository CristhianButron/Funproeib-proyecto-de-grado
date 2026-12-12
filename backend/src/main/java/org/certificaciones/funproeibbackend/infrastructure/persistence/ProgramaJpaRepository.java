package org.certificaciones.funproeibbackend.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

// Adaptador Spring Data del puerto ProgramaRepository.
public interface ProgramaJpaRepository extends JpaRepository<Programa, Long>, ProgramaRepository {

    // Bloquea la fila (SELECT ... FOR UPDATE) para que dos postulaciones simultáneas no cuenten cupos con el mismo número viejo.
    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Programa p where p.id = :id")
    Optional<Programa> findByIdParaActualizar(Long id);
}
