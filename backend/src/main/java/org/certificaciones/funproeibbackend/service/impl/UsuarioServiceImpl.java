package org.certificaciones.funproeibbackend.service.impl;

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
import org.certificaciones.funproeibbackend.exception.BusinessException;
import org.certificaciones.funproeibbackend.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.model.Ciudad;
import org.certificaciones.funproeibbackend.model.Postulacion;
import org.certificaciones.funproeibbackend.model.Programa;
import org.certificaciones.funproeibbackend.model.Usuario;
import org.certificaciones.funproeibbackend.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.model.enums.Permiso;
import org.certificaciones.funproeibbackend.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.repository.CiudadRepository;
import org.certificaciones.funproeibbackend.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.repository.EvaluacionRepository;
import org.certificaciones.funproeibbackend.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.repository.RespuestaPostulacionRepository;
import org.certificaciones.funproeibbackend.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.security.JwtService;
import org.certificaciones.funproeibbackend.service.EmailService;
import org.certificaciones.funproeibbackend.service.UsuarioService;
import org.certificaciones.funproeibbackend.util.ArchivoUtil;
import org.certificaciones.funproeibbackend.util.CorreoDesechableValidator;
import org.certificaciones.funproeibbackend.util.TipoArchivoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private static final String ALFABETO_PASSWORD_TEMPORAL = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final int LONGITUD_PASSWORD_TEMPORAL = 10;
    private static final int HORAS_VALIDEZ_TOKEN_VERIFICACION = 24;
    private static final int HORAS_VALIDEZ_TOKEN_RECUPERACION = 1;
    private static final Map<String, String> EXTENSIONES_IMAGEN = Map.of(
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg"
    );
    private static final long TAMANO_MAXIMO_CARNET_BYTES = 10L * 1024 * 1024;

    // El comportamiento de un EVALUADOR antes de que existieran los permisos
    // por sección: ver y editar Postulantes/Beneficiarios/Evaluaciones, y ver
    // Reportes. Programas queda afuera a propósito (nunca fue parte del rol
    // EVALUADOR, hay que otorgarlo explícitamente). Ver permisosEfectivos().
    private static final Set<Permiso> PERMISOS_DEFAULT_EVALUADOR = EnumSet.of(
            Permiso.POSTULANTES_VER, Permiso.POSTULANTES_EDITAR,
            Permiso.BENEFICIARIOS_VER, Permiso.BENEFICIARIOS_EDITAR,
            Permiso.EVALUACIONES_VER, Permiso.EVALUACIONES_EDITAR,
            Permiso.REPORTES_VER);

    private final UsuarioRepository usuarioRepository;
    private final CiudadRepository ciudadRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final JwtService jwtService;
    private final PostulacionRepository postulacionRepository;
    private final DocumentoRepository documentoRepository;
    private final RespuestaPostulacionRepository respuestaPostulacionRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final ProgramaRepository programaRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.uploads.dir:uploads}")
    private String uploadsDir;

    @Override
    @Transactional
    public UsuarioResponse registrar(UsuarioRegistroRequest request, MultipartFile carnetAnverso, MultipartFile carnetReverso) {
        validarImagenCarnet(carnetAnverso, "anverso");
        validarImagenCarnet(carnetReverso, "reverso");

        if (usuarioRepository.existsByCorreo(request.getCorreo())) {
            throw new BusinessException("Ya existe un usuario registrado con ese correo");
        }
        if (CorreoDesechableValidator.esDesechable(request.getCorreo())) {
            throw new BusinessException("No se aceptan correos de proveedores de buzón temporal. "
                    + "Usa un correo personal o institucional válido.");
        }
        if (usuarioRepository.existsByCi(request.getCi())) {
            throw new BusinessException("Ya existe un usuario registrado con ese CI");
        }
        validarCarrerasRequeridas(request.getNivelEducativo(), request.getCarreras());

        Ciudad ciudad = ciudadRepository.findById(request.getIdCiudad())
                .orElseThrow(() -> new ResourceNotFoundException("Ciudad no encontrada con id: " + request.getIdCiudad()));
        Ciudad ciudadNacimiento = ciudadRepository.findById(request.getIdCiudadNacimiento())
                .orElseThrow(() -> new ResourceNotFoundException("Ciudad de nacimiento no encontrada con id: " + request.getIdCiudadNacimiento()));

        String contrasenaTemporal = generarContrasenaTemporal();

        Usuario usuario = Usuario.builder()
                .nombre(mayus(request.getNombre()))
                .apellidoPaterno(mayus(request.getApellidoPaterno()))
                .apellidoMaterno(mayus(request.getApellidoMaterno()))
                .correo(request.getCorreo())
                .contrasenaHash(passwordEncoder.encode(contrasenaTemporal))
                .ci(request.getCi())
                .ciExtension(mayus(request.getCiExtension()))
                .rol(RolUsuario.POSTULANTE)
                .fechaRegistro(LocalDate.now())
                .activo(true)
                .emailVerificado(false)
                .tokenVerificacion(UUID.randomUUID().toString())
                .tokenVerificacionExpira(LocalDateTime.now().plusHours(HORAS_VALIDEZ_TOKEN_VERIFICACION))
                .debeCambiarPassword(true)
                .genero(request.getGenero())
                .fechaNacimiento(request.getFechaNacimiento())
                .autoidentificacionEtnica(mayus(request.getAutoidentificacionEtnica()))
                .nivelEducativo(request.getNivelEducativo())
                .ciudad(ciudad)
                .telefono(request.getTelefono())
                .estadoCivil(request.getEstadoCivil())
                .ciudadNacimiento(ciudadNacimiento)
                .provinciaNacimiento(mayus(request.getProvinciaNacimiento()))
                .direccionDomicilio(mayus(request.getDireccionDomicilio()))
                .carreras(mayus(request.getCarreras()))
                .build();

        Usuario guardado = usuarioRepository.save(usuario);

        guardado.setRutaCarnetAnverso(guardarImagenCarnet(guardado.getId(), "anverso", carnetAnverso));
        guardado.setRutaCarnetReverso(guardarImagenCarnet(guardado.getId(), "reverso", carnetReverso));
        guardado = usuarioRepository.save(guardado);

        emailService.enviarVerificacionCuenta(guardado.getCorreo(), guardado.getNombre(), guardado.getTokenVerificacion(), contrasenaTemporal);

        return mapToResponse(guardado);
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

        String contrasenaTemporal = generarContrasenaTemporal();

        Usuario usuario = Usuario.builder()
                .nombre(mayus(request.getNombre()))
                .apellidoPaterno(mayus(request.getApellidoPaterno()))
                .apellidoMaterno(mayus(request.getApellidoMaterno()))
                .correo(request.getCorreo())
                .contrasenaHash(passwordEncoder.encode(contrasenaTemporal))
                .ci(request.getCi())
                .ciExtension(mayus(request.getCiExtension()))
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

        return mapToResponse(guardado);
    }

    private void validarImagenCarnet(MultipartFile archivo, String lado) {
        if (archivo == null || archivo.isEmpty()) {
            throw new BusinessException("Debes subir la foto del " + lado + " de tu carnet de identidad");
        }
        if (archivo.getSize() > TAMANO_MAXIMO_CARNET_BYTES) {
            throw new BusinessException("La foto del " + lado + " del carnet supera el tamaño máximo permitido (10MB)");
        }
        String nombreOriginal = StringUtils.cleanPath(
                archivo.getOriginalFilename() == null ? "" : archivo.getOriginalFilename());
        String extension = ArchivoUtil.obtenerExtension(nombreOriginal);
        if (!EXTENSIONES_IMAGEN.containsKey(extension)) {
            throw new BusinessException("La foto del " + lado + " del carnet debe ser una imagen JPG o PNG");
        }

        // No alcanza con confiar en la extensión del nombre de archivo:
        // cualquiera puede renombrar un video pesado a "foto.jpg" para
        // saltarse el filtro de arriba (ver TipoArchivoValidator).
        try {
            if (!TipoArchivoValidator.contenidoCoincideConExtension(archivo.getBytes(), extension)) {
                throw new BusinessException("La foto del " + lado + " del carnet no es una imagen JPG o PNG válida "
                        + "(¿se renombró un archivo de otro tipo?)");
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer la foto del " + lado + " del carnet", e);
        }
    }

    private String guardarImagenCarnet(Long idUsuario, String lado, MultipartFile archivo) {
        try {
            Path carpetaUsuario = Paths.get(uploadsDir, "usuario-" + idUsuario).toAbsolutePath().normalize();
            Files.createDirectories(carpetaUsuario);

            String extension = ArchivoUtil.obtenerExtension(StringUtils.cleanPath(archivo.getOriginalFilename()));
            String nombreGuardado = "carnet-" + lado + "." + extension;
            Path destino = carpetaUsuario.resolve(nombreGuardado).normalize();
            if (!destino.startsWith(carpetaUsuario)) {
                throw new BusinessException("Nombre de archivo inválido");
            }
            archivo.transferTo(destino);

            return "usuario-" + idUsuario + "/" + nombreGuardado;
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la foto del carnet", e);
        }
    }

    // Después de MAX_INTENTOS_FALLIDOS_LOGIN seguidos con la contraseña
    // incorrecta, la cuenta queda bloqueada por MINUTOS_BLOQUEO_LOGIN: evita
    // que alguien pruebe contraseñas al voleo contra una cuenta ajena.
    private static final int MAX_INTENTOS_FALLIDOS_LOGIN = 3;
    private static final long MINUTOS_BLOQUEO_LOGIN = 15;

    @Override
    // Sin readOnly: tiene que poder persistir el contador de intentos
    // fallidos y el bloqueo. noRollbackFor es necesario porque, si no, el
    // BusinessException de "credenciales incorrectas" (lanzado a propósito
    // en esta misma transacción) revertiría ese mismo guardado.
    @Transactional(noRollbackFor = BusinessException.class)
    public UsuarioResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByCorreo(request.getCorreo())
                .orElseThrow(() -> new BusinessException("Correo o contraseña incorrectos"));

        if (usuario.getBloqueadoHasta() != null) {
            if (usuario.getBloqueadoHasta().isAfter(LocalDateTime.now())) {
                long minutosRestantes = Math.max(1, Duration.between(LocalDateTime.now(), usuario.getBloqueadoHasta()).toMinutes());
                throw new BusinessException("Cuenta bloqueada temporalmente por demasiados intentos fallidos. Vuelve a intentar en " + minutosRestantes + " minuto(s).");
            }
            usuario.setBloqueadoHasta(null);
            usuario.setIntentosFallidos(0);
        }

        if (!passwordEncoder.matches(request.getContrasena(), usuario.getContrasenaHash())) {
            int intentos = (usuario.getIntentosFallidos() == null ? 0 : usuario.getIntentosFallidos()) + 1;
            if (intentos >= MAX_INTENTOS_FALLIDOS_LOGIN) {
                usuario.setIntentosFallidos(0);
                usuario.setBloqueadoHasta(LocalDateTime.now().plusMinutes(MINUTOS_BLOQUEO_LOGIN));
                usuarioRepository.save(usuario);
                throw new BusinessException("Cuenta bloqueada temporalmente por demasiados intentos fallidos. Vuelve a intentar en " + MINUTOS_BLOQUEO_LOGIN + " minutos.");
            }
            usuario.setIntentosFallidos(intentos);
            usuarioRepository.save(usuario);
            throw new BusinessException("Correo o contraseña incorrectos. Te queda(n) " + (MAX_INTENTOS_FALLIDOS_LOGIN - intentos) + " intento(s) antes de que se bloquee la cuenta.");
        }

        if (usuario.getIntentosFallidos() != null && usuario.getIntentosFallidos() > 0) {
            usuario.setIntentosFallidos(0);
            usuarioRepository.save(usuario);
        }

        if (!Boolean.TRUE.equals(usuario.getEmailVerificado())) {
            throw new BusinessException("Debes verificar tu correo electrónico antes de iniciar sesión. Revisa tu bandeja de entrada.");
        }

        if (!Boolean.TRUE.equals(usuario.getIdentidadVerificada())) {
            throw new BusinessException("Tu cuenta está en revisión: un administrador debe verificar la foto de tu carnet de identidad antes de que puedas iniciar sesión.");
        }

        if (Boolean.FALSE.equals(usuario.getActivo())) {
            throw new BusinessException("La cuenta está desactivada");
        }

        UsuarioResponse response = mapToResponse(usuario);
        response.setToken(jwtService.generarToken(usuario.getId(), usuario.getRol(), permisosEfectivos(usuario), programasAsignadosEfectivos(usuario)));
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPorId(Long id) {
        return mapToResponse(buscarUsuario(id));
    }

    @Override
    @Transactional
    public UsuarioResponse actualizarPerfil(Long id, UsuarioActualizarRequest request) {
        Usuario usuario = buscarUsuario(id);

        if (!usuario.getCi().equals(request.getCi()) && usuarioRepository.existsByCi(request.getCi())) {
            throw new BusinessException("Ya existe un usuario registrado con ese CI");
        }
        validarCarrerasRequeridas(request.getNivelEducativo(), request.getCarreras());

        Ciudad ciudad = ciudadRepository.findById(request.getIdCiudad())
                .orElseThrow(() -> new ResourceNotFoundException("Ciudad no encontrada con id: " + request.getIdCiudad()));
        Ciudad ciudadNacimiento = ciudadRepository.findById(request.getIdCiudadNacimiento())
                .orElseThrow(() -> new ResourceNotFoundException("Ciudad de nacimiento no encontrada con id: " + request.getIdCiudadNacimiento()));

        usuario.setNombre(mayus(request.getNombre()));
        usuario.setApellidoPaterno(mayus(request.getApellidoPaterno()));
        usuario.setApellidoMaterno(mayus(request.getApellidoMaterno()));
        usuario.setCi(request.getCi());
        usuario.setCiExtension(mayus(request.getCiExtension()));
        usuario.setGenero(request.getGenero());
        usuario.setFechaNacimiento(request.getFechaNacimiento());
        usuario.setAutoidentificacionEtnica(mayus(request.getAutoidentificacionEtnica()));
        usuario.setNivelEducativo(request.getNivelEducativo());
        usuario.setCiudad(ciudad);
        usuario.setTelefono(request.getTelefono());
        usuario.setEstadoCivil(request.getEstadoCivil());
        usuario.setCiudadNacimiento(ciudadNacimiento);
        usuario.setProvinciaNacimiento(mayus(request.getProvinciaNacimiento()));
        usuario.setDireccionDomicilio(mayus(request.getDireccionDomicilio()));
        usuario.setCarreras(mayus(request.getCarreras()));

        usuarioRepository.save(usuario);
        return mapToResponse(usuario);
    }

    @Override
    @Transactional
    public UsuarioResponse editarDatosBasicos(Long id, UsuarioEditarBasicoRequest request) {
        Usuario usuario = buscarUsuario(id);

        if (!usuario.getCi().equals(request.getCi()) && usuarioRepository.existsByCi(request.getCi())) {
            throw new BusinessException("Ya existe un usuario registrado con ese CI");
        }

        usuario.setNombre(mayus(request.getNombre()));
        usuario.setApellidoPaterno(mayus(request.getApellidoPaterno()));
        usuario.setApellidoMaterno(mayus(request.getApellidoMaterno()));
        usuario.setCi(request.getCi());
        usuario.setCiExtension(mayus(request.getCiExtension()));

        usuarioRepository.save(usuario);
        return mapToResponse(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarTodos() {
        return usuarioRepository.findAllConUbicacion().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UsuarioResponse> listarPaginado(int pagina, int tamano, String busqueda, RolUsuario rol) {
        String patron = StringUtils.hasText(busqueda) ? "%" + busqueda.trim().toLowerCase() + "%" : null;
        Pageable pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), 100),
                Sort.by("apellidoPaterno", "nombre"));
        return PageResponse.de(usuarioRepository.buscarPaginado(rol, patron, pageable).map(this::mapToResponse));
    }

    @Override
    @Transactional
    public void verificarCorreo(String token) {
        Usuario usuario = usuarioRepository.findByTokenVerificacion(token)
                .orElseThrow(() -> new BusinessException("El enlace de verificación no es válido"));

        if (Boolean.TRUE.equals(usuario.getEmailVerificado())) {
            return;
        }
        if (usuario.getTokenVerificacionExpira() == null || usuario.getTokenVerificacionExpira().isBefore(LocalDateTime.now())) {
            throw new BusinessException("El enlace de verificación expiró. Solicita uno nuevo.");
        }

        usuario.setEmailVerificado(true);
        usuario.setTokenVerificacion(null);
        usuario.setTokenVerificacionExpira(null);
        usuarioRepository.save(usuario);
    }

    @Override
    @Transactional
    public void reenviarVerificacion(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new BusinessException("No existe una cuenta registrada con ese correo"));

        if (Boolean.TRUE.equals(usuario.getEmailVerificado())) {
            throw new BusinessException("Esta cuenta ya fue verificada, puedes iniciar sesión");
        }

        String contrasenaTemporal = generarContrasenaTemporal();
        usuario.setContrasenaHash(passwordEncoder.encode(contrasenaTemporal));
        usuario.setTokenVerificacion(UUID.randomUUID().toString());
        usuario.setTokenVerificacionExpira(LocalDateTime.now().plusHours(HORAS_VALIDEZ_TOKEN_VERIFICACION));
        usuarioRepository.save(usuario);

        emailService.enviarVerificacionCuenta(usuario.getCorreo(), usuario.getNombre(), usuario.getTokenVerificacion(), contrasenaTemporal);
    }

    @Override
    @Transactional
    public void cambiarPassword(CambiarPasswordRequest request) {
        Usuario usuario = usuarioRepository.findById(request.getIdUsuario())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + request.getIdUsuario()));

        if (!passwordEncoder.matches(request.getContrasenaActual(), usuario.getContrasenaHash())) {
            throw new BusinessException("La contraseña actual no es correcta");
        }

        usuario.setContrasenaHash(passwordEncoder.encode(request.getContrasenaNueva()));
        usuario.setDebeCambiarPassword(false);
        usuarioRepository.save(usuario);
    }

    @Override
    @Transactional
    public void cambiarPasswordObligatorio(CambiarPasswordObligatorioRequest request) {
        Usuario usuario = usuarioRepository.findById(request.getIdUsuario())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + request.getIdUsuario()));

        // No pide la contraseña actual (ver el DTO): por eso, a diferencia de
        // cambiarPassword, esto solo vale para quien todavía tiene pendiente
        // el cambio obligatorio del primer ingreso. Alguien que ya lo hizo no
        // puede usar este atajo para cambiarse la contraseña sin la actual.
        if (!Boolean.TRUE.equals(usuario.getDebeCambiarPassword())) {
            throw new BusinessException("Esta operación es solo para el cambio de contraseña obligatorio del primer ingreso");
        }

        usuario.setContrasenaHash(passwordEncoder.encode(request.getContrasenaNueva()));
        usuario.setDebeCambiarPassword(false);
        usuarioRepository.save(usuario);
    }

    // A diferencia de cambiarPassword/restablecerPassword, esto lo dispara un
    // ADMIN desde el panel (para cuando alguien olvidó su contraseña y no
    // puede pedir el enlace de recuperación, p. ej. porque ya no tiene
    // acceso a ese correo): no pide la actual, y la persona puede usar la
    // nueva de inmediato, sin el cambio obligatorio del primer ingreso. Para
    // otro ADMIN no aplica: que un admin pueda fijarle una contraseña a otro
    // sin que lo sepa sería tomar control de su cuenta.
    @Override
    @Transactional
    public void cambiarPasswordAdmin(Long id, AdminCambiarPasswordRequest request) {
        Usuario usuario = buscarUsuario(id);
        if (usuario.getRol() == RolUsuario.ADMIN) {
            throw new BusinessException("No se puede cambiar la contraseña de otro administrador desde este panel");
        }

        usuario.setContrasenaHash(passwordEncoder.encode(request.getContrasenaNueva()));
        usuario.setDebeCambiarPassword(false);
        usuarioRepository.save(usuario);
    }

    @Override
    @Transactional
    public void solicitarRecuperacionPassword(String correo) {
        // A propósito no revela si el correo existe o no (ni con una excepción
        // ni con el tiempo de respuesta): si alguien no encontrara nada acá,
        // igual sabría que esa cuenta no existe, lo que es información que no
        // le corresponde. Por eso el controlador siempre responde 204 pase lo
        // que pase adentro.
        usuarioRepository.findByCorreo(correo).ifPresent(usuario -> {
            usuario.setTokenRecuperacion(UUID.randomUUID().toString());
            usuario.setTokenRecuperacionExpira(LocalDateTime.now().plusHours(HORAS_VALIDEZ_TOKEN_RECUPERACION));
            usuarioRepository.save(usuario);
            emailService.enviarRecuperacionPassword(usuario.getCorreo(), usuario.getNombre(), usuario.getTokenRecuperacion());
        });
    }

    @Override
    @Transactional
    public void restablecerPassword(RestablecerPasswordRequest request) {
        Usuario usuario = usuarioRepository.findByTokenRecuperacion(request.getToken())
                .orElseThrow(() -> new BusinessException("El enlace para restablecer la contraseña no es válido"));

        if (usuario.getTokenRecuperacionExpira() == null || usuario.getTokenRecuperacionExpira().isBefore(LocalDateTime.now())) {
            throw new BusinessException("El enlace para restablecer la contraseña expiró. Solicita uno nuevo.");
        }

        usuario.setContrasenaHash(passwordEncoder.encode(request.getContrasenaNueva()));
        usuario.setDebeCambiarPassword(false);
        usuario.setTokenRecuperacion(null);
        usuario.setTokenRecuperacionExpira(null);
        usuarioRepository.save(usuario);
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
        return mapToResponse(usuario);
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
        return mapToResponse(usuario);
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
        return mapToResponse(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> evaluadoresAsignadosDePrograma(Long idPrograma) {
        if (!programaRepository.existsById(idPrograma)) {
            throw new ResourceNotFoundException("Programa no encontrado con id: " + idPrograma);
        }
        return usuarioRepository.findEvaluadoresAsignadosA(idPrograma).stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Reemplaza TODA la lista de evaluadores de este programa (el formulario
    // de programa la manda completa, no un delta): a los que estaban
    // asignados y ya no vienen se les quita este programa; a los nuevos se
    // les agrega. No toca los demás programas que cada evaluador ya tuviera.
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

    @Override
    @Transactional(readOnly = true)
    public ArchivoDescargable obtenerCarnet(Long id, boolean anverso) {
        Usuario usuario = buscarUsuario(id);
        String ruta = anverso ? usuario.getRutaCarnetAnverso() : usuario.getRutaCarnetReverso();
        if (ruta == null) {
            throw new ResourceNotFoundException("Este usuario no tiene foto de carnet (" + (anverso ? "anverso" : "reverso") + ") cargada");
        }

        String nombreArchivo = Paths.get(ruta).getFileName().toString();
        return ArchivoUtil.resolverDescargable(uploadsDir, ruta, nombreArchivo,
                "La foto del carnet ya no está disponible en el servidor", "No se pudo leer la foto del carnet");
    }

    // Filtra en memoria en vez de con una consulta derivada
    // ("findByIdentidadVerificadaFalse"): en SQL, "= false" o "<> true" no
    // devuelve las filas con NULL (p. ej. cuentas sembradas antes de este
    // campo existir), así que se quedarían sin aparecer en vez de aparecer
    // como pendientes.
    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarPendientesIdentidad() {
        return usuarioRepository.findAllConUbicacion().stream()
                .filter(u -> !Boolean.TRUE.equals(u.getIdentidadVerificada()))
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public UsuarioResponse verificarIdentidad(Long id) {
        Usuario usuario = buscarUsuario(id);
        if (usuario.getRutaCarnetAnverso() == null || usuario.getRutaCarnetReverso() == null) {
            throw new BusinessException("No se puede verificar la identidad: faltan las fotos del carnet");
        }
        usuario.setIdentidadVerificada(true);
        return mapToResponse(usuarioRepository.save(usuario));
    }

    // Rechazar la identidad no deja un estado "rechazada" guardado: se
    // considera un intento de falsificación de identidad, así que se da de
    // baja la cuenta completa (y todas sus postulaciones, documentos,
    // respuestas y evaluaciones) y se le avisa por correo. Es una acción
    // irreversible a propósito -no hay vuelta atrás una vez confirmada desde
    // el panel de administración.
    @Override
    @Transactional
    public void rechazarIdentidad(Long id) {
        Usuario usuario = buscarUsuario(id);
        String correo = usuario.getCorreo();
        String nombre = usuario.getNombre();

        List<Postulacion> postulaciones = postulacionRepository.findByUsuarioId(id);
        for (Postulacion p : postulaciones) {
            evaluacionRepository.findByPostulacionId(p.getId()).ifPresent(evaluacionRepository::delete);
            respuestaPostulacionRepository.deleteAll(respuestaPostulacionRepository.findByPostulacionId(p.getId()));
            documentoRepository.deleteAll(documentoRepository.findByPostulacionId(p.getId()));
        }
        postulacionRepository.deleteAll(postulaciones);
        usuarioRepository.delete(usuario);

        emailService.enviarRechazoIdentidad(correo, nombre);
    }

    // Distinto de rechazarIdentidad: esto es una baja administrativa normal
    // (sin correo de aviso por falsificación), para cuentas que ya no
    // corresponden que existan. Activo/inactivo sigue siendo la forma de
    // suspender sin perder el historial; esto lo borra todo sin vuelta atrás.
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

        List<Postulacion> postulaciones = postulacionRepository.findByUsuarioId(id);
        for (Postulacion p : postulaciones) {
            evaluacionRepository.findByPostulacionId(p.getId()).ifPresent(evaluacionRepository::delete);
            respuestaPostulacionRepository.deleteAll(respuestaPostulacionRepository.findByPostulacionId(p.getId()));
            documentoRepository.deleteAll(documentoRepository.findByPostulacionId(p.getId()));
        }
        postulacionRepository.deleteAll(postulaciones);
        usuarioRepository.delete(usuario);
    }

    /**
     * Evita que se degrade o desactive al último administrador activo del
     * sistema, lo que dejaría el panel de administración inaccesible para
     * todos.
     */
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

    // Un set vacío no significa "sin permisos": significa "nunca se
    // configuró", así que se resuelve a los permisos por defecto. Esto
    // evita tener que migrar datos para las cuentas EVALUADOR creadas antes
    // de que existieran los permisos por sección, y es el único lugar que
    // decide esto -lo usan tanto el login (para armar el JWT) como el mapeo
    // a UsuarioResponse (para lo que ve el admin), así que nunca quedan
    // desincronizados.
    private Set<Permiso> permisosEfectivos(Usuario usuario) {
        if (usuario.getRol() != RolUsuario.EVALUADOR) {
            return Set.of();
        }
        return usuario.getPermisos().isEmpty() ? PERMISOS_DEFAULT_EVALUADOR : usuario.getPermisos();
    }

    // A diferencia de permisosEfectivos, acá un conjunto vacío NO tiene un
    // default que lo reemplace: significa "sin restricción" (ve todos los
    // programas), que es justamente el comportamiento de siempre. Por eso
    // no hace falta una constante PROGRAMAS_DEFAULT: el "default" ya es el
    // conjunto vacío tal cual.
    private Set<Long> programasAsignadosEfectivos(Usuario usuario) {
        return usuario.getRol() == RolUsuario.EVALUADOR ? usuario.getProgramasAsignados() : Set.of();
    }

    // Solo quien cursó/cursa secundaria puede no tener carrera todavía; para
    // cualquier otro nivel educativo, al menos una carrera u ocupación es
    // obligatoria (usado tanto al registrarse como al editar el perfil).
    private void validarCarrerasRequeridas(NivelEducativo nivelEducativo, List<String> carreras) {
        if (nivelEducativo != NivelEducativo.SECUNDARIA && (carreras == null || carreras.isEmpty())) {
            throw new BusinessException("Debe indicar al menos una carrera o profesión");
        }
    }

    // Todo dato de texto del postulante se guarda en mayúsculas -salvo el
    // correo- para que la sistematización interna de la fundación (reportes,
    // bases de datos) sea consistente sin importar cómo lo haya tipeado cada
    // quien.
    private static String mayus(String texto) {
        return texto == null ? null : texto.toUpperCase();
    }

    // Collectors.toList() y no Stream.toList(): Hibernate necesita mutar en
    // el sitio la colección de "carreras" (un @ElementCollection) al
    // sincronizarla, y la lista inmutable que devuelve Stream.toList()
    // lanza UnsupportedOperationException en ese momento.
    private static List<String> mayus(List<String> textos) {
        if (textos == null) {
            return new ArrayList<>();
        }
        return textos.stream().map(UsuarioServiceImpl::mayus).collect(Collectors.toCollection(ArrayList::new));
    }

    private String generarContrasenaTemporal() {
        StringBuilder sb = new StringBuilder(LONGITUD_PASSWORD_TEMPORAL);
        for (int i = 0; i < LONGITUD_PASSWORD_TEMPORAL; i++) {
            sb.append(ALFABETO_PASSWORD_TEMPORAL.charAt(secureRandom.nextInt(ALFABETO_PASSWORD_TEMPORAL.length())));
        }
        return sb.toString();
    }

    private UsuarioResponse mapToResponse(Usuario usuario) {
        Integer edad = null;
        if (usuario.getFechaNacimiento() != null) {
            edad = Period.between(usuario.getFechaNacimiento(), LocalDate.now()).getYears();
        }

        return UsuarioResponse.builder()
                .id(usuario.getId())
                .nombre(usuario.getNombre())
                .apellidoPaterno(usuario.getApellidoPaterno())
                .apellidoMaterno(usuario.getApellidoMaterno())
                .nombreCompleto(usuario.getNombreCompleto())
                .correo(usuario.getCorreo())
                .ci(usuario.getCi())
                .ciExtension(usuario.getCiExtension())
                .rol(usuario.getRol())
                .fechaRegistro(usuario.getFechaRegistro())
                .activo(usuario.getActivo())
                .emailVerificado(usuario.getEmailVerificado())
                .identidadVerificada(usuario.getIdentidadVerificada())
                .debeCambiarPassword(usuario.getDebeCambiarPassword())
                .permisos(permisosEfectivos(usuario))
                .programasAsignados(usuario.getRol() == RolUsuario.EVALUADOR ? Set.copyOf(usuario.getProgramasAsignados()) : Set.of())
                .genero(usuario.getGenero())
                .fechaNacimiento(usuario.getFechaNacimiento())
                .edad(edad)
                .autoidentificacionEtnica(usuario.getAutoidentificacionEtnica())
                .nivelEducativo(usuario.getNivelEducativo())
                .idCiudad(usuario.getCiudad() != null ? usuario.getCiudad().getId() : null)
                .ciudad(usuario.getCiudad() != null ? usuario.getCiudad().getNombre() : null)
                .idPais(usuario.getCiudad() != null && usuario.getCiudad().getPais() != null ? usuario.getCiudad().getPais().getId() : null)
                .pais(usuario.getCiudad() != null && usuario.getCiudad().getPais() != null ? usuario.getCiudad().getPais().getNombre() : null)
                .telefono(usuario.getTelefono())
                .estadoCivil(usuario.getEstadoCivil())
                .idCiudadNacimiento(usuario.getCiudadNacimiento() != null ? usuario.getCiudadNacimiento().getId() : null)
                .ciudadNacimiento(usuario.getCiudadNacimiento() != null ? usuario.getCiudadNacimiento().getNombre() : null)
                .idPaisNacimiento(usuario.getCiudadNacimiento() != null && usuario.getCiudadNacimiento().getPais() != null ? usuario.getCiudadNacimiento().getPais().getId() : null)
                .paisNacimiento(usuario.getCiudadNacimiento() != null && usuario.getCiudadNacimiento().getPais() != null ? usuario.getCiudadNacimiento().getPais().getNombre() : null)
                .provinciaNacimiento(usuario.getProvinciaNacimiento())
                .direccionDomicilio(usuario.getDireccionDomicilio())
                .carreras(List.copyOf(usuario.getCarreras()))
                .build();
    }
}
