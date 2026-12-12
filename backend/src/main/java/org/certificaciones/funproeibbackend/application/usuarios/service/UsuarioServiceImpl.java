package org.certificaciones.funproeibbackend.application.usuarios.service;

import org.certificaciones.funproeibbackend.application.comun.dto.PageResponse;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioActualizarRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioCrearRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioEditarBasicoRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.UsuarioService;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import org.certificaciones.funproeibbackend.application.port.CodificadorContrasena;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.application.port.UsuarioActual;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Ciudad;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.CiudadRepository;
import org.certificaciones.funproeibbackend.domain.repository.EvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final CiudadRepository ciudadRepository;
    private final CodificadorContrasena codificadorContrasena;
    private final EmailService emailService;
    private final PostulacionRepository postulacionRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final ProgramaRepository programaRepository;
    private final BajaDeCuentaService bajaDeCuenta;
    private final AccesoPrograma accesoPrograma;
    private final UsuarioActual usuarioActual;

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPorId(Long id) {
        Usuario usuario = buscarUsuario(id);
        // Un evaluador restringido solo ve su propio perfil y el de quienes postularon a sus programas.
        if (usuarioActual.id().filter(id::equals).isEmpty()) {
            accesoPrograma.verificarAccesoAAlguno(postulacionRepository.findByUsuarioId(id).stream()
                    .map(p -> p.getPrograma().getId())
                    .toList());
        }
        return UsuarioMapper.mapToResponse(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarTodos() {
        return usuarioRepository.findAllConUbicacion().stream()
                .map(UsuarioMapper::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UsuarioResponse> listarPaginado(int pagina, int tamano, String busqueda, RolUsuario rol) {
        String patron = busqueda != null && !busqueda.isBlank() ? "%" + busqueda.trim().toLowerCase() + "%" : null;
        return PageResponse.de(usuarioRepository.buscarPaginado(rol, patron, Math.max(pagina, 0), Math.min(Math.max(tamano, 1), 100))
                .map(UsuarioMapper::mapToResponse));
    }

    @Override
    @Transactional
    public UsuarioResponse crear(UsuarioCrearRequest request) {
        if (usuarioRepository.existsByCorreo(request.getCorreo())) {
            throw new BusinessException("Ya existe un usuario registrado con ese correo");
        }
        if (usuarioRepository.existsByCi(request.getCi())) {
            throw new BusinessException("Ya existe un usuario registrado con ese CI");
        }

        String contrasenaTemporal = ContrasenaTemporal.generar();

        Usuario usuario = Usuario.builder()
                .nombre(DatosPersonales.mayus(request.getNombre()))
                .apellidoPaterno(DatosPersonales.mayus(request.getApellidoPaterno()))
                .apellidoMaterno(DatosPersonales.mayus(request.getApellidoMaterno()))
                .correo(request.getCorreo())
                .contrasenaHash(codificadorContrasena.codificar(contrasenaTemporal))
                .ci(request.getCi())
                .ciExtension(DatosPersonales.mayus(request.getCiExtension()))
                .rol(request.getRol())
                .fechaRegistro(LocalDate.now())
                .activo(true)
                .emailVerificado(true)
                .identidadVerificada(true)
                .debeCambiarPassword(true)
                .permisos(request.getRol() == RolUsuario.EVALUADOR && request.getPermisos() != null && !request.getPermisos().isEmpty()
                        ? EnumSet.copyOf(request.getPermisos()) : EnumSet.noneOf(Permiso.class))
                .build();

        Usuario guardado = usuarioRepository.save(usuario);
        emailService.enviarCuentaCreadaPorAdmin(guardado.getCorreo(), guardado.getNombre(), contrasenaTemporal);

        return UsuarioMapper.mapToResponse(guardado);
    }

    @Override
    @Transactional
    public UsuarioResponse actualizarPerfil(Long id, UsuarioActualizarRequest request) {
        Usuario usuario = buscarUsuario(id);

        if (!usuario.getCi().equals(request.getCi()) && usuarioRepository.existsByCi(request.getCi())) {
            throw new BusinessException("Ya existe un usuario registrado con ese CI");
        }
        DatosPersonales.validarCarrerasRequeridas(request.getNivelEducativo(), request.getCarreras());

        Ciudad ciudad = ciudadRepository.findById(request.getIdCiudad())
                .orElseThrow(() -> new ResourceNotFoundException("Ciudad no encontrada con id: " + request.getIdCiudad()));
        Ciudad ciudadNacimiento = ciudadRepository.findById(request.getIdCiudadNacimiento())
                .orElseThrow(() -> new ResourceNotFoundException("Ciudad de nacimiento no encontrada con id: " + request.getIdCiudadNacimiento()));

        usuario.setNombre(DatosPersonales.mayus(request.getNombre()));
        usuario.setApellidoPaterno(DatosPersonales.mayus(request.getApellidoPaterno()));
        usuario.setApellidoMaterno(DatosPersonales.mayus(request.getApellidoMaterno()));
        usuario.setCi(request.getCi());
        usuario.setCiExtension(DatosPersonales.mayus(request.getCiExtension()));
        usuario.setGenero(request.getGenero());
        usuario.setFechaNacimiento(request.getFechaNacimiento());
        usuario.setAutoidentificacionEtnica(DatosPersonales.mayus(request.getAutoidentificacionEtnica()));
        usuario.setNivelEducativo(request.getNivelEducativo());
        usuario.setCiudad(ciudad);
        usuario.setTelefono(request.getTelefono());
        usuario.setEstadoCivil(request.getEstadoCivil());
        usuario.setCiudadNacimiento(ciudadNacimiento);
        usuario.setProvinciaNacimiento(DatosPersonales.mayus(request.getProvinciaNacimiento()));
        usuario.setDireccionDomicilio(DatosPersonales.mayus(request.getDireccionDomicilio()));
        usuario.setCarreras(DatosPersonales.mayus(request.getCarreras()));

        usuarioRepository.save(usuario);
        return UsuarioMapper.mapToResponse(usuario);
    }

    @Override
    @Transactional
    public UsuarioResponse editarDatosBasicos(Long id, UsuarioEditarBasicoRequest request) {
        Usuario usuario = buscarUsuario(id);

        if (!usuario.getCi().equals(request.getCi()) && usuarioRepository.existsByCi(request.getCi())) {
            throw new BusinessException("Ya existe un usuario registrado con ese CI");
        }

        usuario.setNombre(DatosPersonales.mayus(request.getNombre()));
        usuario.setApellidoPaterno(DatosPersonales.mayus(request.getApellidoPaterno()));
        usuario.setApellidoMaterno(DatosPersonales.mayus(request.getApellidoMaterno()));
        usuario.setCi(request.getCi());
        usuario.setCiExtension(DatosPersonales.mayus(request.getCiExtension()));

        usuarioRepository.save(usuario);
        return UsuarioMapper.mapToResponse(usuario);
    }

    @Override
    @Transactional
    public UsuarioResponse cambiarRol(Long id, RolUsuario nuevoRol) {
        Usuario usuario = buscarUsuario(id);
        if (usuario.getRol() != nuevoRol) {
            validarNoDejaSistemaSinAdmin(usuario);
            usuario.setRol(nuevoRol);
            usuarioRepository.save(usuario);
        }
        return UsuarioMapper.mapToResponse(usuario);
    }

    @Override
    @Transactional
    public UsuarioResponse cambiarActivo(Long id, boolean activo) {
        Usuario usuario = buscarUsuario(id);
        if (!activo && Boolean.TRUE.equals(usuario.getActivo())) {
            validarNoDejaSistemaSinAdmin(usuario);
        }
        usuario.setActivo(activo);
        usuarioRepository.save(usuario);
        return UsuarioMapper.mapToResponse(usuario);
    }

    @Override
    @Transactional
    public UsuarioResponse actualizarPermisos(Long id, Set<Permiso> permisos) {
        Usuario usuario = buscarUsuario(id);
        if (usuario.getRol() != RolUsuario.EVALUADOR) {
            throw new BusinessException("Los permisos solo aplican a cuentas con rol EVALUADOR");
        }
        usuario.setPermisos(permisos == null || permisos.isEmpty() ? EnumSet.noneOf(Permiso.class) : EnumSet.copyOf(permisos));
        usuarioRepository.save(usuario);
        return UsuarioMapper.mapToResponse(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> evaluadoresAsignadosDePrograma(Long idPrograma) {
        if (!programaRepository.existsById(idPrograma)) {
            throw new ResourceNotFoundException("Programa no encontrado con id: " + idPrograma);
        }
        return usuarioRepository.findEvaluadoresAsignadosA(idPrograma).stream()
                .map(UsuarioMapper::mapToResponse)
                .toList();
    }

    // Reemplaza TODA la lista de evaluadores de este programa (sin tocar los demás programas de cada uno).
    @Override
    @Transactional
    public void actualizarEvaluadoresDePrograma(Long idPrograma, Set<Long> idsEvaluadores) {
        if (!programaRepository.existsById(idPrograma)) {
            throw new ResourceNotFoundException("Programa no encontrado con id: " + idPrograma);
        }
        Set<Long> nuevos = idsEvaluadores == null ? Set.of() : idsEvaluadores;
        List<Usuario> evaluadoresNuevos = usuarioRepository.findAllById(nuevos);
        if (evaluadoresNuevos.size() != nuevos.size() || evaluadoresNuevos.stream().anyMatch(u -> u.getRol() != RolUsuario.EVALUADOR)) {
            throw new BusinessException("Hay un usuario que no existe o no tiene rol EVALUADOR entre los que intentas asignar");
        }

        List<Usuario> actuales = usuarioRepository.findEvaluadoresAsignadosA(idPrograma);
        for (Usuario u : actuales) {
            if (!nuevos.contains(u.getId())) {
                u.getProgramasAsignados().remove(idPrograma);
            }
        }
        for (Usuario u : evaluadoresNuevos) {
            u.getProgramasAsignados().add(idPrograma);
        }
        usuarioRepository.saveAll(actuales);
        usuarioRepository.saveAll(evaluadoresNuevos);
    }

    // Baja administrativa normal (sin correo de falsificación); distinto de desactivar, esto borra todo sin vuelta atrás.
    @Override
    @Transactional
    public void eliminar(Long id) {
        Usuario usuario = buscarUsuario(id);
        if (usuario.getRol() == RolUsuario.ADMIN) {
            validarNoDejaSistemaSinAdmin(usuario);
        }
        if (evaluacionRepository.existsByEvaluadorId(id)) {
            throw new BusinessException("No se puede eliminar: este usuario ya registró evaluaciones. Desactívalo en vez de eliminarlo.");
        }

        bajaDeCuenta.eliminarConSusDatos(usuario);
    }

    // Evita degradar/desactivar al último administrador activo (dejaría el panel inaccesible para todos).
    private void validarNoDejaSistemaSinAdmin(Usuario usuario) {
        if (usuario.getRol() == RolUsuario.ADMIN && Boolean.TRUE.equals(usuario.getActivo())
                && usuarioRepository.countByRolAndActivoTrue(RolUsuario.ADMIN) <= 1) {
            throw new BusinessException("No se puede dejar al sistema sin ningún administrador activo");
        }
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));
    }
}
