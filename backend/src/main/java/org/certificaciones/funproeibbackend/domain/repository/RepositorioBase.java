package org.certificaciones.funproeibbackend.domain.repository;

import java.util.List;
import java.util.Optional;

// Operaciones comunes de los puertos de persistencia. Las firmas coinciden con las de Spring Data a propósito:
// así el adaptador (infrastructure.persistence) las implementa solo, sin que el dominio conozca Spring.
public interface RepositorioBase<T, ID> {

    <S extends T> S save(S entidad);

    <S extends T> List<S> saveAll(Iterable<S> entidades);

    Optional<T> findById(ID id);

    boolean existsById(ID id);

    List<T> findAll();

    List<T> findAllById(Iterable<ID> ids);

    long count();

    void delete(T entidad);

    void deleteAll(Iterable<? extends T> entidades);
}
