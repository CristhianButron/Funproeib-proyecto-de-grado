package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.Pais;
import org.certificaciones.funproeibbackend.domain.repository.PaisRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto PaisRepository.
public interface PaisJpaRepository extends JpaRepository<Pais, Long>, PaisRepository {
}
