package org.certificaciones.funproeibbackend.application.usuarios.usecase;

import org.certificaciones.funproeibbackend.application.comun.dto.PageResponse;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioActualizarRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioCrearRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioEditarBasicoRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import java.util.List;
import java.util.Set;

public interface UsuarioService {

    UsuarioResponse crear(UsuarioCrearRequest request);

    UsuarioResponse obtenerPorId(Long id);

    UsuarioResponse actualizarPerfil(Long id, UsuarioActualizarRequest request);

    UsuarioResponse editarDatosBasicos(Long id, UsuarioEditarBasicoRequest request);

    List<UsuarioResponse> listarTodos();

    PageResponse<UsuarioResponse> listarPaginado(int pagina, int tamano, String busqueda, RolUsuario rol);

    UsuarioResponse cambiarRol(Long id, RolUsuario nuevoRol);

    UsuarioResponse cambiarActivo(Long id, boolean activo);

    UsuarioResponse actualizarPermisos(Long id, Set<Permiso> permisos);

    List<UsuarioResponse> evaluadoresAsignadosDePrograma(Long idPrograma);

    void actualizarEvaluadoresDePrograma(Long idPrograma, Set<Long> idsEvaluadores);

    void eliminar(Long id);
}
