package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto DocumentoRepository.
public interface DocumentoJpaRepository extends JpaRepository<Documento, Long>, DocumentoRepository {
}
