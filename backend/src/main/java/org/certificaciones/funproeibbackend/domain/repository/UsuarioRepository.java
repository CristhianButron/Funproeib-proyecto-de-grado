package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.enums.Genero;
import org.certificaciones.funproeibbackend.domain.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.model.Pagina;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends RepositorioBase<Usuario, Long> {

    List<Usuario> findAllConUbicacion();

    // Filtra en la base de datos (a diferencia de findAllConUbicacion). "patronBusqueda" es un LIKE en minúsculas; null = sin filtro.
    // Ordena por apellido paterno y nombre.
    Pagina<Usuario> buscarPaginado(RolUsuario rol, String patronBusqueda, int pagina, int tamano);

    Optional<Usuario> findByCorreo(String correo);

    Optional<Usuario> findByCi(String ci);

    List<Usuario> findByCiIn(List<String> cis);

    Optional<Usuario> findByTokenVerificacion(String tokenVerificacion);

    Optional<Usuario> findByTokenRecuperacion(String tokenRecuperacion);

    Optional<Usuario> findByTokenCorreccion(String tokenCorreccion);

    boolean existsByCorreo(String correo);

    boolean existsByCi(String ci);

    List<Usuario> findByRol(RolUsuario rol);

    List<Usuario> findByRolIn(List<RolUsuario> roles);

    long countByRolAndActivoTrue(RolUsuario rol);

    List<Usuario> findByGenero(Genero genero);

    List<Usuario> findByNivelEducativo(NivelEducativo nivelEducativo);

    List<Usuario> findByAutoidentificacionEtnica(String autoidentificacionEtnica);

    List<Usuario> findEvaluadoresAsignadosA(Long idPrograma);
}
