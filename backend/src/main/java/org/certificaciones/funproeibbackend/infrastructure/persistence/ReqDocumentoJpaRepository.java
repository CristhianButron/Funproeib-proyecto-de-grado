package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.ReqDocumento;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto ReqDocumentoRepository.
public interface ReqDocumentoJpaRepository extends JpaRepository<ReqDocumento, Long>, ReqDocumentoRepository {
}
