package org.certificaciones.funproeibbackend.service;

import org.certificaciones.funproeibbackend.dto.AdminCambiarPasswordRequest;
import org.certificaciones.funproeibbackend.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.dto.CambiarPasswordObligatorioRequest;
import org.certificaciones.funproeibbackend.dto.CambiarPasswordRequest;
import org.certificaciones.funproeibbackend.dto.LoginRequest;
import org.certificaciones.funproeibbackend.dto.PageResponse;
import org.certificaciones.funproeibbackend.dto.RestablecerPasswordRequest;
import org.certificaciones.funproeibbackend.dto.UsuarioActualizarRequest;
import org.certificaciones.funproeibbackend.dto.UsuarioCrearRequest;
import org.certificaciones.funproeibbackend.dto.UsuarioEditarBasicoRequest;
import org.certificaciones.funproeibbackend.dto.UsuarioRegistroRequest;
import org.certificaciones.funproeibbackend.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.model.enums.Permiso;
import org.certificaciones.funproeibbackend.model.enums.RolUsuario;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

public interface UsuarioService {
    UsuarioResponse registrar(UsuarioRegistroRequest request, MultipartFile carnetAnverso, MultipartFile carnetReverso);
    UsuarioResponse crear(UsuarioCrearRequest request);
    UsuarioResponse login(LoginRequest request);
    UsuarioResponse obtenerPorId(Long id);
    UsuarioResponse actualizarPerfil(Long id, UsuarioActualizarRequest request);
    UsuarioResponse editarDatosBasicos(Long id, UsuarioEditarBasicoRequest request);
    List<UsuarioResponse> listarTodos();
    PageResponse<UsuarioResponse> listarPaginado(int pagina, int tamano, String busqueda, RolUsuario rol);
    void verificarCorreo(String token);
    void reenviarVerificacion(String correo);
    void cambiarPassword(CambiarPasswordRequest request);
    void cambiarPasswordObligatorio(CambiarPasswordObligatorioRequest request);
    void solicitarRecuperacionPassword(String correo);
    void restablecerPassword(RestablecerPasswordRequest request);
    void cambiarPasswordAdmin(Long id, AdminCambiarPasswordRequest request);
    UsuarioResponse cambiarRol(Long id, RolUsuario nuevoRol);
    UsuarioResponse cambiarActivo(Long id, boolean activo);
    UsuarioResponse actualizarPermisos(Long id, Set<Permiso> permisos);
    List<UsuarioResponse> evaluadoresAsignadosDePrograma(Long idPrograma);
    void actualizarEvaluadoresDePrograma(Long idPrograma, Set<Long> idsEvaluadores);
    ArchivoDescargable obtenerCarnet(Long id, boolean anverso);
    List<UsuarioResponse> listarPendientesIdentidad();
    UsuarioResponse verificarIdentidad(Long id);
    void rechazarIdentidad(Long id);
    void eliminar(Long id);
}