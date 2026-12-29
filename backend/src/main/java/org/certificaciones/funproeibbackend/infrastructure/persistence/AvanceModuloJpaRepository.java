package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.AvanceModulo;
import org.certificaciones.funproeibbackend.domain.repository.AvanceModuloRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto AvanceModuloRepository.
public interface AvanceModuloJpaRepository extends JpaRepository<AvanceModulo, Long>, AvanceModuloRepository {
}
