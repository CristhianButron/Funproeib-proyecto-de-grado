package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.AccesoDocumento;
import org.certificaciones.funproeibbackend.domain.repository.AccesoDocumentoRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto AccesoDocumentoRepository.
public interface AccesoDocumentoJpaRepository extends JpaRepository<AccesoDocumento, Long>, AccesoDocumentoRepository {
}
