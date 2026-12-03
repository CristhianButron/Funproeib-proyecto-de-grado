package org.certificaciones.funproeibbackend.repository;

import org.certificaciones.funproeibbackend.model.Usuario;
import org.certificaciones.funproeibbackend.model.enums.Genero;
import org.certificaciones.funproeibbackend.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.model.enums.RolUsuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // LEFT JOIN FETCH para evitar N+1: mapToResponse siempre lee ciudad/ciudadNacimiento (LAZY).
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
    Page<Usuario> buscarPaginado(@Param("rol") RolUsuario rol, @Param("busqueda") String busqueda, Pageable pageable);

    Optional<Usuario> findByCorreo(String correo);

    Optional<Usuario> findByCi(String ci);

    List<Usuario> findByCiIn(List<String> cis);

    Optional<Usuario> findByTokenVerificacion(String tokenVerificacion);

    Optional<Usuario> findByTokenRecuperacion(String tokenRecuperacion);

    boolean existsByCorreo(String correo);

    boolean existsByCi(String ci);

    List<Usuario> findByRol(RolUsuario rol);

    List<Usuario> findByRolIn(List<RolUsuario> roles);

    long countByRolAndActivoTrue(RolUsuario rol);

    List<Usuario> findByGenero(Genero genero);

    List<Usuario> findByNivelEducativo(NivelEducativo nivelEducativo);

    List<Usuario> findByAutoidentificacionEtnica(String autoidentificacionEtnica);

    // Lado inverso de Usuario.programasAsignados (@ElementCollection, necesita JOIN explícito en JPQL).
    @Query("SELECT u FROM Usuario u JOIN u.programasAsignados p WHERE p = :idPrograma AND u.rol = 'EVALUADOR'")
    List<Usuario> findEvaluadoresAsignadosA(@Param("idPrograma") Long idPrograma);
}
