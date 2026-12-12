package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.Pagina;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

// Adaptador Spring Data del puerto UsuarioRepository.
public interface UsuarioJpaRepository extends JpaRepository<Usuario, Long>, UsuarioRepository {

    // LEFT JOIN FETCH para evitar N+1: mapToResponse siempre lee ciudad/ciudadNacimiento (LAZY).
    @Override
    @Query("SELECT u FROM Usuario u " +
            "LEFT JOIN FETCH u.ciudad c LEFT JOIN FETCH c.pais " +
            "LEFT JOIN FETCH u.ciudadNacimiento cn LEFT JOIN FETCH cn.pais")
    List<Usuario> findAllConUbicacion();

    // Filtra en la base de datos (a diferencia de findAllConUbicacion); countQuery es obligatorio porque count() con FETCH no es válido en JPQL.
    @Query(value = "SELECT u FROM Usuario u " +
            "LEFT JOIN FETCH u.ciudad c LEFT JOIN FETCH c.pais " +
            "LEFT JOIN FETCH u.ciudadNacimiento cn LEFT JOIN FETCH cn.pais " +
            "WHERE (:rol IS NULL OR u.rol = :rol) " +
            "AND (:busqueda IS NULL OR LOWER(u.nombre) LIKE :busqueda OR LOWER(u.apellidoPaterno) LIKE :busqueda " +
            "OR LOWER(u.apellidoMaterno) LIKE :busqueda OR LOWER(u.correo) LIKE :busqueda OR LOWER(u.ci) LIKE :busqueda)",
            countQuery = "SELECT count(u) FROM Usuario u " +
            "WHERE (:rol IS NULL OR u.rol = :rol) " +
            "AND (:busqueda IS NULL OR LOWER(u.nombre) LIKE :busqueda OR LOWER(u.apellidoPaterno) LIKE :busqueda " +
            "OR LOWER(u.apellidoMaterno) LIKE :busqueda OR LOWER(u.correo) LIKE :busqueda OR LOWER(u.ci) LIKE :busqueda)")
    Page<Usuario> buscarPagina(@Param("rol") RolUsuario rol, @Param("busqueda") String busqueda, Pageable pageable);

    @Override
    default Pagina<Usuario> buscarPaginado(RolUsuario rol, String patronBusqueda, int pagina, int tamano) {
        Page<Usuario> page = buscarPagina(rol, patronBusqueda, PageRequest.of(pagina, tamano, Sort.by("apellidoPaterno", "nombre")));
        return new Pagina<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    // Lado inverso de Usuario.programasAsignados (@ElementCollection, necesita JOIN explícito en JPQL).
    @Override
    @Query("SELECT u FROM Usuario u JOIN u.programasAsignados p WHERE p = :idPrograma AND u.rol = 'EVALUADOR'")
    List<Usuario> findEvaluadoresAsignadosA(@Param("idPrograma") Long idPrograma);
}
