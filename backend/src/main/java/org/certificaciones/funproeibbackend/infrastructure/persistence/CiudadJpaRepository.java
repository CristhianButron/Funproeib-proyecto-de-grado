package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.Ciudad;
import org.certificaciones.funproeibbackend.domain.repository.CiudadRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto CiudadRepository.
public interface CiudadJpaRepository extends JpaRepository<Ciudad, Long>, CiudadRepository {
}
