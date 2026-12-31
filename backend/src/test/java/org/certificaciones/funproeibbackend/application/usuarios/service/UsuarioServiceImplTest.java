package org.certificaciones.funproeibbackend.application.usuarios.service;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.usuarios.dto.AdminCambiarPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.CambiarPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.LoginRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.RestablecerPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioActualizarRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioCrearRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioRegistroRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.repository.DetalleEvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.AvanceModuloRepository;
import org.certificaciones.funproeibbackend.domain.repository.CorreoSalienteRepository;
import org.certificaciones.funproeibbackend.domain.repository.HistorialEstadoPostulacionRepository;
import org.certificaciones.funproeibbackend.infrastructure.security.UsuarioActualSpring;
import org.certificaciones.funproeibbackend.infrastructure.security.AccesoProgramaService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.certificaciones.funproeibbackend.application.port.CodificadorContrasena;
import org.certificaciones.funproeibbackend.application.port.GeneradorToken;
import org.certificaciones.funproeibbackend.infrastructure.storage.AlmacenamientoArchivosLocal;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Ciudad;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.application.port.SolicitudLecturaCarnet;
import org.certificaciones.funproeibbackend.application.usuarios.dto.MedicionRevision;
import org.certificaciones.funproeibbackend.domain.repository.LecturaCarnetRepository;
import org.certificaciones.funproeibbackend.domain.repository.TiempoRevisionRepository;
import org.certificaciones.funproeibbackend.domain.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.CiudadRepository;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.EvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.domain.repository.RespuestaPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.certificaciones.funproeibbackend.domain.repository.AccesoDocumentoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UsuarioService - registro, verificación de correo y autenticación")
class UsuarioServiceImplTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private CiudadRepository ciudadRepository;
    @Mock private CodificadorContrasena codificadorContrasena;
    @Mock private EmailService emailService;
    @Mock private GeneradorToken generadorToken;
    @Mock private PostulacionRepository postulacionRepository;
    @Mock private DocumentoRepository documentoRepository;
    @Mock private RespuestaPostulacionRepository respuestaPostulacionRepository;
    @Mock private EvaluacionRepository evaluacionRepository;
    @Mock private ProgramaRepository programaRepository;

    @Mock private HistorialEstadoPostulacionRepository historialRepository;
    @Mock private AvanceModuloRepository avanceModuloRepository;
    @Mock private CorreoSalienteRepository correoRepository;
    @Mock private DetalleEvaluacionRepository detalleEvaluacionRepository;

    private UsuarioServiceImpl service;
    private RegistroCuentaServiceImpl registro;
    private AutenticacionServiceImpl autenticacion;
    private ContrasenaServiceImpl contrasenas;
    private IdentidadServiceImpl identidad;

    @Mock
    private SolicitudLecturaCarnet lecturaCarnet;

    @Mock
    private TiempoRevisionRepository tiempoRepository;

    @TempDir
    Path carpetaSubidas;

    private ArchivoSubido carnetAnverso;
    private ArchivoSubido carnetReverso;

    // Magic bytes reales: desde que UsuarioServiceImpl valida el contenido
    // real del archivo (no solo la extensión, ver TipoArchivoValidator), un
    // ArchivoSubido con contenido arbitrario ya no pasa la validación.
    private static final byte[] JPEG_VALIDO = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x01, 0x02};
    private static final byte[] PNG_VALIDO = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};

    @BeforeEach
    void setUp() {
        var almacenamiento = new AlmacenamientoArchivosLocal(carpetaSubidas.toString());
        var baja = new BajaDeCuentaService(usuarioRepository, postulacionRepository, historialRepository, avanceModuloRepository, evaluacionRepository,
                detalleEvaluacionRepository, respuestaPostulacionRepository, documentoRepository,
                mock(AccesoDocumentoRepository.class), correoRepository, mock(LecturaCarnetRepository.class), almacenamiento);
        service = new UsuarioServiceImpl(usuarioRepository, ciudadRepository, codificadorContrasena, emailService,
                postulacionRepository, evaluacionRepository, programaRepository, baja, new AccesoProgramaService(), new UsuarioActualSpring());
        registro = new RegistroCuentaServiceImpl(usuarioRepository, ciudadRepository, codificadorContrasena, emailService, almacenamiento, lecturaCarnet);
        autenticacion = new AutenticacionServiceImpl(usuarioRepository, codificadorContrasena, generadorToken);
        contrasenas = new ContrasenaServiceImpl(usuarioRepository, codificadorContrasena, emailService);
        identidad = new IdentidadServiceImpl(usuarioRepository, emailService, almacenamiento, baja, tiempoRepository);
        carnetAnverso = new ArchivoSubido("anverso.jpg", JPEG_VALIDO);
        carnetReverso = new ArchivoSubido("reverso.png", PNG_VALIDO);
    }

    @Test
    @DisplayName("El registro asigna rol POSTULANTE, genera contraseña temporal y deja la cuenta sin verificar")
    void registrar_asignaRolPostulanteYEnviaVerificacion() {
        UsuarioRegistroRequest req = new UsuarioRegistroRequest();
        req.setNombre("Ana");
        req.setApellidoPaterno("Quispe");
        req.setCorreo("ana@correo.com");
        req.setCi("999888");
        req.setIdCiudad(1L);
        req.setIdCiudadNacimiento(1L);
        req.setNivelEducativo(NivelEducativo.SECUNDARIA);

        Ciudad ciudad = Ciudad.builder().id(1L).nombre("La Paz").build();

        when(usuarioRepository.existsByCorreo("ana@correo.com")).thenReturn(false);
        when(usuarioRepository.existsByCi("999888")).thenReturn(false);
        when(ciudadRepository.findById(1L)).thenReturn(Optional.of(ciudad));
        when(codificadorContrasena.codificar(anyString())).thenReturn("HASH");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse res = registro.registrar(req, carnetAnverso, carnetReverso);

        assertThat(res.getRol()).isEqualTo(RolUsuario.POSTULANTE);
        assertThat(res.getCorreo()).isEqualTo("ana@correo.com");
        assertThat(res.getEmailVerificado()).isFalse();
        assertThat(res.getIdentidadVerificada()).isFalse();
        assertThat(res.getDebeCambiarPassword()).isTrue();
        verify(emailService).enviarVerificacionCuenta(eq("ana@correo.com"), eq("ANA"), anyString(), anyString());
    }

    @Test
    @DisplayName("El registro guarda las dos fotos del carnet en disco")
    void registrar_guardaFotosDelCarnetEnDisco() {
        UsuarioRegistroRequest req = requestValido();
        Ciudad ciudad = Ciudad.builder().id(1L).nombre("La Paz").build();

        when(usuarioRepository.existsByCorreo("ana@correo.com")).thenReturn(false);
        when(usuarioRepository.existsByCi("999888")).thenReturn(false);
        when(ciudadRepository.findById(1L)).thenReturn(Optional.of(ciudad));
        when(codificadorContrasena.codificar(anyString())).thenReturn("HASH");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            if (u.getId() == null) u.setId(42L);
            return u;
        });

        UsuarioResponse res = registro.registrar(req, carnetAnverso, carnetReverso);

        assertThat(res.getId()).isEqualTo(42L);
        assertThat(carpetaSubidas.resolve("usuario-42")).isDirectoryContaining("glob:**/carnet-anverso-*.jpg")
                .isDirectoryContaining("glob:**/carnet-reverso-*.png");
    }

    @Test
    @DisplayName("Rechaza el registro si falta la foto del anverso")
    void registrar_sinCarnetAnverso_lanzaExcepcion() {
        UsuarioRegistroRequest req = requestValido();
        ArchivoSubido vacio = new ArchivoSubido("", new byte[0]);

        assertThatThrownBy(() -> registro.registrar(req, vacio, carnetReverso))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("anverso");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza el registro si la foto del carnet no es una imagen JPG o PNG")
    void registrar_carnetConExtensionNoPermitida_lanzaExcepcion() {
        UsuarioRegistroRequest req = requestValido();
        ArchivoSubido pdf = new ArchivoSubido("anverso.pdf", "x".getBytes());

        assertThatThrownBy(() -> registro.registrar(req, pdf, carnetReverso))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("JPG o PNG");
        verify(usuarioRepository, never()).save(any());
    }

    private UsuarioRegistroRequest requestValido() {
        UsuarioRegistroRequest req = new UsuarioRegistroRequest();
        req.setNombre("Ana");
        req.setApellidoPaterno("Quispe");
        req.setCorreo("ana@correo.com");
        req.setCi("999888");
        req.setIdCiudad(1L);
        req.setIdCiudadNacimiento(1L);
        req.setNivelEducativo(NivelEducativo.SECUNDARIA);
        return req;
    }

    @Test
    @DisplayName("Rechaza el registro si el correo ya existe")
    void registrar_correoDuplicado_lanzaExcepcion() {
        UsuarioRegistroRequest req = new UsuarioRegistroRequest();
        req.setCorreo("ana@correo.com");
        when(usuarioRepository.existsByCorreo("ana@correo.com")).thenReturn(true);

        assertThatThrownBy(() -> registro.registrar(req, carnetAnverso, carnetReverso))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("correo");
    }

    @Test
    @DisplayName("Rechaza el registro si el correo es de un proveedor de buzón temporal")
    void registrar_correoDesechable_lanzaExcepcion() {
        UsuarioRegistroRequest req = new UsuarioRegistroRequest();
        req.setCorreo("ana@mailinator.com");
        when(usuarioRepository.existsByCorreo("ana@mailinator.com")).thenReturn(false);

        assertThatThrownBy(() -> registro.registrar(req, carnetAnverso, carnetReverso))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("buzón temporal");

        verify(usuarioRepository, never()).existsByCi(anyString());
    }

    @Test
    @DisplayName("Rechaza el registro si el nivel educativo es superior a secundaria y no indica carrera")
    void registrar_nivelSuperiorSinCarreras_lanzaExcepcion() {
        UsuarioRegistroRequest req = new UsuarioRegistroRequest();
        req.setCorreo("ana@correo.com");
        req.setCi("999888");
        req.setNivelEducativo(NivelEducativo.LICENCIATURA);
        req.setCarreras(List.of());

        when(usuarioRepository.existsByCorreo("ana@correo.com")).thenReturn(false);
        when(usuarioRepository.existsByCi("999888")).thenReturn(false);

        assertThatThrownBy(() -> registro.registrar(req, carnetAnverso, carnetReverso))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("carrera");
    }

    @Test
    @DisplayName("Permite el registro con nivel superior si indica al menos una carrera")
    void registrar_nivelSuperiorConCarreras_permiteRegistro() {
        UsuarioRegistroRequest req = new UsuarioRegistroRequest();
        req.setNombre("Ana");
        req.setApellidoPaterno("Quispe");
        req.setCorreo("ana@correo.com");
        req.setCi("999888");
        req.setIdCiudad(1L);
        req.setIdCiudadNacimiento(1L);
        req.setNivelEducativo(NivelEducativo.LICENCIATURA);
        req.setCarreras(List.of("Licenciatura en Educación"));

        Ciudad ciudad = Ciudad.builder().id(1L).nombre("La Paz").build();

        when(usuarioRepository.existsByCorreo("ana@correo.com")).thenReturn(false);
        when(usuarioRepository.existsByCi("999888")).thenReturn(false);
        when(ciudadRepository.findById(1L)).thenReturn(Optional.of(ciudad));
        when(codificadorContrasena.codificar(anyString())).thenReturn("HASH");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse res = registro.registrar(req, carnetAnverso, carnetReverso);

        assertThat(res.getCarreras()).containsExactly("LICENCIATURA EN EDUCACIÓN");
    }

    @Test
    @DisplayName("actualizarPerfil guarda los nuevos datos y los refleja en la respuesta")
    void actualizarPerfil_datosValidos_actualizaYMapea() {
        Usuario usuario = Usuario.builder().id(5L).nombre("Ana").apellidoPaterno("Quispe")
                .ci("1111111").nivelEducativo(NivelEducativo.SECUNDARIA).build();
        UsuarioActualizarRequest req = new UsuarioActualizarRequest();
        req.setNombre("Ana María");
        req.setApellidoPaterno("Quispe");
        req.setCi("2222222");
        req.setIdCiudad(1L);
        req.setIdCiudadNacimiento(1L);
        req.setNivelEducativo(NivelEducativo.SECUNDARIA);
        req.setTelefono("70011111");

        Ciudad ciudad = Ciudad.builder().id(1L).nombre("La Paz").build();
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.existsByCi("2222222")).thenReturn(false);
        when(ciudadRepository.findById(1L)).thenReturn(Optional.of(ciudad));

        UsuarioResponse res = service.actualizarPerfil(5L, req);

        assertThat(res.getNombre()).isEqualTo("ANA MARÍA");
        assertThat(res.getCi()).isEqualTo("2222222");
        assertThat(res.getTelefono()).isEqualTo("70011111");
        verify(usuarioRepository).save(usuario);
    }

    @Test
    @DisplayName("actualizarPerfil permite conservar el mismo CI sin disparar el chequeo de duplicado")
    void actualizarPerfil_mismoCiPropio_noValidaDuplicado() {
        Usuario usuario = Usuario.builder().id(5L).ci("1111111").nivelEducativo(NivelEducativo.SECUNDARIA).build();
        UsuarioActualizarRequest req = new UsuarioActualizarRequest();
        req.setCi("1111111");
        req.setIdCiudad(1L);
        req.setIdCiudadNacimiento(1L);
        req.setNivelEducativo(NivelEducativo.SECUNDARIA);

        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(usuario));
        when(ciudadRepository.findById(1L)).thenReturn(Optional.of(Ciudad.builder().id(1L).build()));

        service.actualizarPerfil(5L, req);

        verify(usuarioRepository, never()).existsByCi(anyString());
    }

    @Test
    @DisplayName("actualizarPerfil rechaza el CI si ya lo tiene otro usuario")
    void actualizarPerfil_ciDeOtroUsuario_lanzaExcepcion() {
        Usuario usuario = Usuario.builder().id(5L).ci("1111111").build();
        UsuarioActualizarRequest req = new UsuarioActualizarRequest();
        req.setCi("9999999");

        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.existsByCi("9999999")).thenReturn(true);

        assertThatThrownBy(() -> service.actualizarPerfil(5L, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("CI");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizarPerfil exige al menos una carrera si el nivel educativo es superior a secundaria")
    void actualizarPerfil_nivelSuperiorSinCarreras_lanzaExcepcion() {
        Usuario usuario = Usuario.builder().id(5L).ci("1111111").build();
        UsuarioActualizarRequest req = new UsuarioActualizarRequest();
        req.setCi("1111111");
        req.setNivelEducativo(NivelEducativo.LICENCIATURA);
        req.setCarreras(List.of());

        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.actualizarPerfil(5L, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("carrera");
    }

    @Test
    @DisplayName("Login exitoso con credenciales correctas y correo verificado")
    void login_credencialesCorrectas_devuelveUsuario() {
        Usuario usuario = Usuario.builder().id(1L).correo("admin@funproeib.org")
                .contrasenaHash("HASH").rol(RolUsuario.ADMIN).activo(true).emailVerificado(true)
                .identidadVerificada(true).nombre("Admin").build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("admin@funproeib.org");
        req.setContrasena("admin12345");

        when(usuarioRepository.findByCorreo("admin@funproeib.org")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("admin12345", "HASH")).thenReturn(true);
        when(generadorToken.generarToken(eq(1L), eq(RolUsuario.ADMIN), any(), any())).thenReturn("fake-token");

        UsuarioResponse res = autenticacion.login(req);

        assertThat(res.getRol()).isEqualTo(RolUsuario.ADMIN);
        assertThat(res.getToken()).isEqualTo("fake-token");
    }

    @Test
    @DisplayName("Login falla con contraseña incorrecta")
    void login_passwordIncorrecta_lanzaExcepcion() {
        Usuario usuario = Usuario.builder().id(1L).correo("admin@funproeib.org")
                .contrasenaHash("HASH").activo(true).build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("admin@funproeib.org");
        req.setContrasena("malaclave");

        when(usuarioRepository.findByCorreo("admin@funproeib.org")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("malaclave", "HASH")).thenReturn(false);

        assertThatThrownBy(() -> autenticacion.login(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("incorrectos");
    }

    @Test
    @DisplayName("Login falla si el correo todavía no fue verificado")
    void login_correoNoVerificado_lanzaExcepcion() {
        Usuario usuario = Usuario.builder().id(1L).correo("nueva@correo.com")
                .contrasenaHash("HASH").activo(true).emailVerificado(false).build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("nueva@correo.com");
        req.setContrasena("clave1234");

        when(usuarioRepository.findByCorreo("nueva@correo.com")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("clave1234", "HASH")).thenReturn(true);

        assertThatThrownBy(() -> autenticacion.login(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("verificar");
    }

    @Test
    @DisplayName("Login falla si el correo está verificado pero la identidad todavía no")
    void login_identidadNoVerificada_lanzaExcepcion() {
        Usuario usuario = Usuario.builder().id(1L).correo("nueva@correo.com")
                .contrasenaHash("HASH").activo(true).emailVerificado(true).identidadVerificada(false).build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("nueva@correo.com");
        req.setContrasena("clave1234");

        when(usuarioRepository.findByCorreo("nueva@correo.com")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("clave1234", "HASH")).thenReturn(true);

        assertThatThrownBy(() -> autenticacion.login(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("revisión");
        verify(generadorToken, never()).generarToken(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Login con contraseña incorrecta incrementa el contador de intentos fallidos")
    void login_passwordIncorrecta_incrementaIntentosFallidos() {
        Usuario usuario = Usuario.builder().id(1L).correo("admin@funproeib.org")
                .contrasenaHash("HASH").activo(true).intentosFallidos(1).build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("admin@funproeib.org");
        req.setContrasena("malaclave");

        when(usuarioRepository.findByCorreo("admin@funproeib.org")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("malaclave", "HASH")).thenReturn(false);

        assertThatThrownBy(() -> autenticacion.login(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Te queda(n) 1 intento(s)");
        assertThat(usuario.getIntentosFallidos()).isEqualTo(2);
        assertThat(usuario.getBloqueadoHasta()).isNull();
        verify(usuarioRepository).save(usuario);
    }

    @Test
    @DisplayName("Al tercer intento fallido seguido, la cuenta queda bloqueada")
    void login_tercerIntentoFallido_bloqueaLaCuenta() {
        Usuario usuario = Usuario.builder().id(1L).correo("admin@funproeib.org")
                .contrasenaHash("HASH").activo(true).intentosFallidos(2).build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("admin@funproeib.org");
        req.setContrasena("malaclave");

        when(usuarioRepository.findByCorreo("admin@funproeib.org")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("malaclave", "HASH")).thenReturn(false);

        assertThatThrownBy(() -> autenticacion.login(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("bloqueada temporalmente");
        assertThat(usuario.getIntentosFallidos()).isZero();
        assertThat(usuario.getBloqueadoHasta()).isAfter(LocalDateTime.now());
    }

    @Test
    @DisplayName("Login rechazado mientras la cuenta sigue bloqueada, incluso con la contraseña correcta")
    void login_cuentaBloqueada_rechazaAunConCredencialesCorrectas() {
        Usuario usuario = Usuario.builder().id(1L).correo("admin@funproeib.org")
                .contrasenaHash("HASH").activo(true).bloqueadoHasta(LocalDateTime.now().plusMinutes(10)).build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("admin@funproeib.org");
        req.setContrasena("clave1234");

        when(usuarioRepository.findByCorreo("admin@funproeib.org")).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> autenticacion.login(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("bloqueada temporalmente");
        verify(codificadorContrasena, never()).coincide(any(), any());
    }

    @Test
    @DisplayName("Pasado el tiempo de bloqueo, el login vuelve a evaluarse normalmente")
    void login_bloqueoYaExpirado_vuelveAEvaluarCredenciales() {
        Usuario usuario = Usuario.builder().id(1L).correo("admin@funproeib.org")
                .contrasenaHash("HASH").rol(RolUsuario.ADMIN).activo(true).emailVerificado(true).identidadVerificada(true)
                .intentosFallidos(0).bloqueadoHasta(LocalDateTime.now().minusMinutes(1)).build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("admin@funproeib.org");
        req.setContrasena("clave1234");

        when(usuarioRepository.findByCorreo("admin@funproeib.org")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("clave1234", "HASH")).thenReturn(true);
        when(generadorToken.generarToken(any(), any(), any(), any())).thenReturn("tok");

        autenticacion.login(req);

        assertThat(usuario.getBloqueadoHasta()).isNull();
        assertThat(usuario.getIntentosFallidos()).isZero();
    }

    @Test
    @DisplayName("Login exitoso después de un intento fallido anterior resetea el contador")
    void login_exitosoTrasIntentoFallido_reseteaContador() {
        Usuario usuario = Usuario.builder().id(1L).correo("admin@funproeib.org")
                .contrasenaHash("HASH").rol(RolUsuario.ADMIN).activo(true).emailVerificado(true).identidadVerificada(true)
                .intentosFallidos(2).build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("admin@funproeib.org");
        req.setContrasena("clave1234");

        when(usuarioRepository.findByCorreo("admin@funproeib.org")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("clave1234", "HASH")).thenReturn(true);
        when(generadorToken.generarToken(any(), any(), any(), any())).thenReturn("tok");

        autenticacion.login(req);

        assertThat(usuario.getIntentosFallidos()).isZero();
        verify(usuarioRepository).save(usuario);
    }

    @Test
    @DisplayName("Verificar correo con token válido marca la cuenta como verificada")
    void verificarCorreo_tokenValido_marcaVerificado() {
        Usuario usuario = Usuario.builder().id(1L).correo("ana@correo.com")
                .emailVerificado(false).tokenVerificacion("token-123")
                .tokenVerificacionExpira(LocalDateTime.now().plusHours(1)).build();

        when(usuarioRepository.findByTokenVerificacion("token-123")).thenReturn(Optional.of(usuario));

        registro.verificarCorreo("token-123");

        assertThat(usuario.getEmailVerificado()).isTrue();
        assertThat(usuario.getTokenVerificacion()).isNull();
        verify(usuarioRepository).save(usuario);
    }

    @Test
    @DisplayName("Verificar correo con token vencido lanza excepción")
    void verificarCorreo_tokenExpirado_lanzaExcepcion() {
        Usuario usuario = Usuario.builder().id(1L).correo("ana@correo.com")
                .emailVerificado(false).tokenVerificacion("token-123")
                .tokenVerificacionExpira(LocalDateTime.now().minusMinutes(1)).build();

        when(usuarioRepository.findByTokenVerificacion("token-123")).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> registro.verificarCorreo("token-123"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("expiró");
    }

    @Test
    @DisplayName("Verificar correo con token inexistente lanza excepción")
    void verificarCorreo_tokenInvalido_lanzaExcepcion() {
        when(usuarioRepository.findByTokenVerificacion("no-existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> registro.verificarCorreo("no-existe"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Cambiar contraseña con la actual correcta la actualiza y desmarca el flag")
    void cambiarPassword_actualCorrecta_actualiza() {
        Usuario usuario = Usuario.builder().id(1L).contrasenaHash("HASH_VIEJO").debeCambiarPassword(true).build();
        CambiarPasswordRequest req = new CambiarPasswordRequest();
        req.setIdUsuario(1L);
        req.setContrasenaActual("temporal123");
        req.setContrasenaNueva("nuevaClave123");

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("temporal123", "HASH_VIEJO")).thenReturn(true);
        when(codificadorContrasena.codificar("nuevaClave123")).thenReturn("HASH_NUEVO");

        contrasenas.cambiarPassword(req);

        assertThat(usuario.getContrasenaHash()).isEqualTo("HASH_NUEVO");
        assertThat(usuario.getDebeCambiarPassword()).isFalse();
    }

    @Test
    @DisplayName("Cambiar contraseña con la actual incorrecta lanza excepción")
    void cambiarPassword_actualIncorrecta_lanzaExcepcion() {
        Usuario usuario = Usuario.builder().id(1L).contrasenaHash("HASH_VIEJO").debeCambiarPassword(true).build();
        CambiarPasswordRequest req = new CambiarPasswordRequest();
        req.setIdUsuario(1L);
        req.setContrasenaActual("incorrecta");
        req.setContrasenaNueva("nuevaClave123");

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("incorrecta", "HASH_VIEJO")).thenReturn(false);

        assertThatThrownBy(() -> contrasenas.cambiarPassword(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("actual");
    }

    @Test
    @DisplayName("Solicitar recuperación con un correo existente genera token y envía el correo")
    void solicitarRecuperacion_correoExiste_generaTokenYEnviaCorreo() {
        Usuario usuario = Usuario.builder().id(1L).correo("ana@correo.com").nombre("Ana").build();
        when(usuarioRepository.findByCorreo("ana@correo.com")).thenReturn(Optional.of(usuario));

        contrasenas.solicitarRecuperacionPassword("ana@correo.com");

        assertThat(usuario.getTokenRecuperacion()).isNotBlank();
        assertThat(usuario.getTokenRecuperacionExpira()).isAfter(LocalDateTime.now());
        verify(usuarioRepository).save(usuario);
        verify(emailService).enviarRecuperacionPassword(eq("ana@correo.com"), eq("Ana"), anyString());
    }

    @Test
    @DisplayName("Solicitar recuperación con un correo inexistente no lanza excepción ni envía nada")
    void solicitarRecuperacion_correoNoExiste_noHaceNadaVisible() {
        when(usuarioRepository.findByCorreo("fantasma@correo.com")).thenReturn(Optional.empty());

        contrasenas.solicitarRecuperacionPassword("fantasma@correo.com");

        verify(usuarioRepository, never()).save(any());
        verify(emailService, never()).enviarRecuperacionPassword(any(), any(), any());
    }

    @Test
    @DisplayName("Restablecer contraseña con token válido la actualiza y limpia el token")
    void restablecerPassword_tokenValido_actualizaContrasena() {
        Usuario usuario = Usuario.builder().id(1L).contrasenaHash("HASH_VIEJO")
                .tokenRecuperacion("token-456").tokenRecuperacionExpira(LocalDateTime.now().plusMinutes(30))
                .debeCambiarPassword(false).build();
        RestablecerPasswordRequest req = new RestablecerPasswordRequest();
        req.setToken("token-456");
        req.setContrasenaNueva("nuevaClave123");

        when(usuarioRepository.findByTokenRecuperacion("token-456")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.codificar("nuevaClave123")).thenReturn("HASH_NUEVO");

        contrasenas.restablecerPassword(req);

        assertThat(usuario.getContrasenaHash()).isEqualTo("HASH_NUEVO");
        assertThat(usuario.getTokenRecuperacion()).isNull();
        assertThat(usuario.getTokenRecuperacionExpira()).isNull();
        verify(usuarioRepository).save(usuario);
    }

    @Test
    @DisplayName("Restablecer contraseña con token vencido lanza excepción")
    void restablecerPassword_tokenExpirado_lanzaExcepcion() {
        Usuario usuario = Usuario.builder().id(1L).tokenRecuperacion("token-456")
                .tokenRecuperacionExpira(LocalDateTime.now().minusMinutes(1)).build();
        RestablecerPasswordRequest req = new RestablecerPasswordRequest();
        req.setToken("token-456");
        req.setContrasenaNueva("nuevaClave123");

        when(usuarioRepository.findByTokenRecuperacion("token-456")).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> contrasenas.restablecerPassword(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("expiró");
    }

    @Test
    @DisplayName("Restablecer contraseña con token inexistente lanza excepción")
    void restablecerPassword_tokenInvalido_lanzaExcepcion() {
        RestablecerPasswordRequest req = new RestablecerPasswordRequest();
        req.setToken("no-existe");
        req.setContrasenaNueva("nuevaClave123");

        when(usuarioRepository.findByTokenRecuperacion("no-existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contrasenas.restablecerPassword(req))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Cambiar rol de un postulante a evaluador funciona sin restricciones")
    void cambiarRol_postulanteAEvaluador_permiteCambio() {
        Usuario usuario = Usuario.builder().id(2L).rol(RolUsuario.POSTULANTE).activo(true).build();
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));

        UsuarioResponse res = service.cambiarRol(2L, RolUsuario.EVALUADOR);

        assertThat(res.getRol()).isEqualTo(RolUsuario.EVALUADOR);
        verify(usuarioRepository).save(usuario);
    }

    @Test
    @DisplayName("Cambiar rol al mismo valor no hace nada (no guarda)")
    void cambiarRol_mismoRol_noGuarda() {
        Usuario usuario = Usuario.builder().id(2L).rol(RolUsuario.POSTULANTE).activo(true).build();
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));

        service.cambiarRol(2L, RolUsuario.POSTULANTE);

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza degradar al último administrador activo")
    void cambiarRol_ultimoAdminActivo_lanzaExcepcion() {
        Usuario admin = Usuario.builder().id(1L).rol(RolUsuario.ADMIN).activo(true).build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarioRepository.countByRolAndActivoTrue(RolUsuario.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.cambiarRol(1L, RolUsuario.POSTULANTE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("administrador");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Permite degradar a un admin si hay otro administrador activo")
    void cambiarRol_hayOtroAdminActivo_permiteCambio() {
        Usuario admin = Usuario.builder().id(1L).rol(RolUsuario.ADMIN).activo(true).build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarioRepository.countByRolAndActivoTrue(RolUsuario.ADMIN)).thenReturn(2L);

        UsuarioResponse res = service.cambiarRol(1L, RolUsuario.EVALUADOR);

        assertThat(res.getRol()).isEqualTo(RolUsuario.EVALUADOR);
    }

    @Test
    @DisplayName("Rechaza desactivar al último administrador activo")
    void cambiarActivo_ultimoAdminActivo_lanzaExcepcion() {
        Usuario admin = Usuario.builder().id(1L).rol(RolUsuario.ADMIN).activo(true).build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarioRepository.countByRolAndActivoTrue(RolUsuario.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.cambiarActivo(1L, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("administrador");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Permite desactivar a un postulante sin restricciones")
    void cambiarActivo_postulante_permiteDesactivar() {
        Usuario postulante = Usuario.builder().id(3L).rol(RolUsuario.POSTULANTE).activo(true).build();
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(postulante));

        UsuarioResponse res = service.cambiarActivo(3L, false);

        assertThat(res.getActivo()).isFalse();
        verify(usuarioRepository).save(postulante);
    }

    @Test
    @DisplayName("Reactivar un usuario no dispara la validación del último admin")
    void cambiarActivo_reactivar_noValida() {
        Usuario postulante = Usuario.builder().id(3L).rol(RolUsuario.POSTULANTE).activo(false).build();
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(postulante));

        UsuarioResponse res = service.cambiarActivo(3L, true);

        assertThat(res.getActivo()).isTrue();
        verify(usuarioRepository, never()).countByRolAndActivoTrue(any());
    }

    @Test
    @DisplayName("crear un EVALUADOR sin permisos explícitos: se guardan vacíos, pero la respuesta ya muestra los permisos por defecto")
    void crear_evaluadorSinPermisosExplicitos_usaDefaultEnLaRespuesta() {
        UsuarioCrearRequest req = new UsuarioCrearRequest();
        req.setNombre("Eva"); req.setApellidoPaterno("Luadora"); req.setCorreo("eva@correo.com");
        req.setCi("5555555"); req.setRol(RolUsuario.EVALUADOR);

        when(usuarioRepository.existsByCorreo("eva@correo.com")).thenReturn(false);
        when(usuarioRepository.existsByCi("5555555")).thenReturn(false);
        when(codificadorContrasena.codificar(anyString())).thenReturn("HASH");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse res = service.crear(req);

        assertThat(res.getPermisos()).containsExactlyInAnyOrder(
                Permiso.POSTULANTES_VER, Permiso.POSTULANTES_EDITAR,
                Permiso.BENEFICIARIOS_VER, Permiso.BENEFICIARIOS_EDITAR,
                Permiso.EVALUACIONES_VER, Permiso.EVALUACIONES_EDITAR,
                Permiso.REPORTES_VER);
        assertThat(res.getPermisos()).doesNotContain(Permiso.PROGRAMAS_VER, Permiso.PROGRAMAS_EDITAR);
    }

    @Test
    @DisplayName("crear un EVALUADOR con permisos explícitos: se guardan y la respuesta refleja exactamente esos")
    void crear_evaluadorConPermisosExplicitos_losGuardaTalCual() {
        UsuarioCrearRequest req = new UsuarioCrearRequest();
        req.setNombre("Eva"); req.setApellidoPaterno("Luadora"); req.setCorreo("eva2@correo.com");
        req.setCi("5555556"); req.setRol(RolUsuario.EVALUADOR);
        req.setPermisos(EnumSet.of(Permiso.PROGRAMAS_VER, Permiso.PROGRAMAS_EDITAR));

        when(usuarioRepository.existsByCorreo("eva2@correo.com")).thenReturn(false);
        when(usuarioRepository.existsByCi("5555556")).thenReturn(false);
        when(codificadorContrasena.codificar(anyString())).thenReturn("HASH");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse res = service.crear(req);

        assertThat(res.getPermisos()).containsExactly(Permiso.PROGRAMAS_VER, Permiso.PROGRAMAS_EDITAR);
    }

    @Test
    @DisplayName("crear un ADMIN ignora cualquier permiso que venga en la petición")
    void crear_admin_ignoraPermisos() {
        UsuarioCrearRequest req = new UsuarioCrearRequest();
        req.setNombre("Ad"); req.setApellidoPaterno("Min"); req.setCorreo("admin2@correo.com");
        req.setCi("5555557"); req.setRol(RolUsuario.ADMIN);
        req.setPermisos(EnumSet.of(Permiso.PROGRAMAS_EDITAR));

        when(usuarioRepository.existsByCorreo("admin2@correo.com")).thenReturn(false);
        when(usuarioRepository.existsByCi("5555557")).thenReturn(false);
        when(codificadorContrasena.codificar(anyString())).thenReturn("HASH");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse res = service.crear(req);

        assertThat(res.getPermisos()).isEmpty();
    }

    @Test
    @DisplayName("actualizarPermisos reemplaza el conjunto guardado de un EVALUADOR")
    void actualizarPermisos_evaluador_reemplazaElConjunto() {
        Usuario evaluador = Usuario.builder().id(4L).rol(RolUsuario.EVALUADOR)
                .permisos(EnumSet.of(Permiso.REPORTES_VER)).build();
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(evaluador));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse res = service.actualizarPermisos(4L, EnumSet.of(Permiso.PROGRAMAS_VER, Permiso.PROGRAMAS_EDITAR));

        assertThat(res.getPermisos()).containsExactly(Permiso.PROGRAMAS_VER, Permiso.PROGRAMAS_EDITAR);
    }

    @Test
    @DisplayName("actualizarPermisos rechaza aplicarse a una cuenta que no es EVALUADOR")
    void actualizarPermisos_noEvaluador_lanzaExcepcion() {
        Usuario admin = Usuario.builder().id(1L).rol(RolUsuario.ADMIN).build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.actualizarPermisos(1L, EnumSet.of(Permiso.PROGRAMAS_EDITAR)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("EVALUADOR");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("evaluadoresAsignadosDePrograma devuelve los evaluadores que ya tienen ese programa")
    void evaluadoresAsignadosDePrograma_devuelveLista() {
        Usuario evaluador = Usuario.builder().id(9L).rol(RolUsuario.EVALUADOR).nombre("Eva").apellidoPaterno("Luadora").build();
        when(programaRepository.existsById(2L)).thenReturn(true);
        when(usuarioRepository.findEvaluadoresAsignadosA(2L)).thenReturn(List.of(evaluador));

        List<UsuarioResponse> res = service.evaluadoresAsignadosDePrograma(2L);

        assertThat(res).hasSize(1);
        assertThat(res.get(0).getId()).isEqualTo(9L);
    }

    @Test
    @DisplayName("evaluadoresAsignadosDePrograma rechaza un programa que no existe")
    void evaluadoresAsignadosDePrograma_programaInexistente_lanzaExcepcion() {
        when(programaRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.evaluadoresAsignadosDePrograma(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("actualizarEvaluadoresDePrograma agrega el programa a los nuevos y lo quita a los que ya no vienen")
    void actualizarEvaluadoresDePrograma_agregaYQuita() {
        Usuario yaAsignado = Usuario.builder().id(5L).rol(RolUsuario.EVALUADOR).programasAsignados(new HashSet<>(Set.of(2L))).build();
        Usuario nuevo = Usuario.builder().id(9L).rol(RolUsuario.EVALUADOR).programasAsignados(new HashSet<>()).build();
        when(programaRepository.existsById(2L)).thenReturn(true);
        when(usuarioRepository.findAllById(Set.of(9L))).thenReturn(List.of(nuevo));
        when(usuarioRepository.findEvaluadoresAsignadosA(2L)).thenReturn(List.of(yaAsignado));

        service.actualizarEvaluadoresDePrograma(2L, Set.of(9L));

        assertThat(yaAsignado.getProgramasAsignados()).doesNotContain(2L);
        assertThat(nuevo.getProgramasAsignados()).contains(2L);
    }

    @Test
    @DisplayName("actualizarEvaluadoresDePrograma rechaza un usuario que no existe o no es EVALUADOR")
    void actualizarEvaluadoresDePrograma_usuarioInvalido_lanzaExcepcion() {
        when(programaRepository.existsById(2L)).thenReturn(true);
        when(usuarioRepository.findAllById(Set.of(1L))).thenReturn(List.of(Usuario.builder().id(1L).rol(RolUsuario.ADMIN).build()));

        assertThatThrownBy(() -> service.actualizarEvaluadoresDePrograma(2L, Set.of(1L)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("EVALUADOR");
    }

    @Test
    @DisplayName("actualizarEvaluadoresDePrograma rechaza un programa que no existe")
    void actualizarEvaluadoresDePrograma_programaInexistente_lanzaExcepcion() {
        when(programaRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.actualizarEvaluadoresDePrograma(99L, Set.of(9L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("actualizarEvaluadoresDePrograma con un conjunto vacío deja el programa sin evaluadores")
    void actualizarEvaluadoresDePrograma_vacio_quitaATodos() {
        Usuario yaAsignado = Usuario.builder().id(5L).rol(RolUsuario.EVALUADOR).programasAsignados(new HashSet<>(Set.of(2L))).build();
        when(programaRepository.existsById(2L)).thenReturn(true);
        when(usuarioRepository.findAllById(Set.<Long>of())).thenReturn(List.of());
        when(usuarioRepository.findEvaluadoresAsignadosA(2L)).thenReturn(List.of(yaAsignado));

        service.actualizarEvaluadoresDePrograma(2L, Set.of());

        assertThat(yaAsignado.getProgramasAsignados()).isEmpty();
    }

    @Test
    @DisplayName("cambiarPasswordAdmin fija la nueva contraseña y limpia el cambio obligatorio")
    void cambiarPasswordAdmin_evaluador_cambiaLaContrasena() {
        Usuario evaluador = Usuario.builder().id(4L).rol(RolUsuario.EVALUADOR)
                .contrasenaHash("HASH_VIEJO").debeCambiarPassword(true).build();
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(evaluador));
        when(codificadorContrasena.codificar("Nueva@1234")).thenReturn("HASH_NUEVO");

        AdminCambiarPasswordRequest req = new AdminCambiarPasswordRequest();
        req.setContrasenaNueva("Nueva@1234");
        contrasenas.cambiarPasswordAdmin(4L, req);

        assertThat(evaluador.getContrasenaHash()).isEqualTo("HASH_NUEVO");
        assertThat(evaluador.getDebeCambiarPassword()).isFalse();
        verify(usuarioRepository).save(evaluador);
    }

    @Test
    @DisplayName("cambiarPasswordAdmin rechaza aplicarse a una cuenta ADMIN")
    void cambiarPasswordAdmin_admin_lanzaExcepcion() {
        Usuario admin = Usuario.builder().id(1L).rol(RolUsuario.ADMIN).contrasenaHash("HASH").build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));

        AdminCambiarPasswordRequest req = new AdminCambiarPasswordRequest();
        req.setContrasenaNueva("Nueva@1234");

        assertThatThrownBy(() -> contrasenas.cambiarPasswordAdmin(1L, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("administrador");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Login de un EVALUADOR sin permisos configurados arma el JWT con los permisos por defecto")
    void login_evaluadorSinPermisosConfigurados_jwtUsaDefault() {
        Usuario usuario = Usuario.builder().id(6L).correo("eva3@correo.com")
                .contrasenaHash("HASH").rol(RolUsuario.EVALUADOR).activo(true).emailVerificado(true)
                .identidadVerificada(true).nombre("Eva").build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("eva3@correo.com");
        req.setContrasena("clave1234");

        when(usuarioRepository.findByCorreo("eva3@correo.com")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("clave1234", "HASH")).thenReturn(true);
        when(generadorToken.generarToken(any(), any(), any(), any())).thenReturn("tok");

        autenticacion.login(req);

        verify(generadorToken).generarToken(eq(6L), eq(RolUsuario.EVALUADOR), eq(Set.of(
                Permiso.POSTULANTES_VER, Permiso.POSTULANTES_EDITAR,
                Permiso.BENEFICIARIOS_VER, Permiso.BENEFICIARIOS_EDITAR,
                Permiso.EVALUACIONES_VER, Permiso.EVALUACIONES_EDITAR,
                Permiso.REPORTES_VER)), any());
    }

    @Test
    @DisplayName("Login de un EVALUADOR con permisos configurados arma el JWT con esos permisos exactos")
    void login_evaluadorConPermisosConfigurados_jwtUsaEsos() {
        Usuario usuario = Usuario.builder().id(7L).correo("eva4@correo.com")
                .contrasenaHash("HASH").rol(RolUsuario.EVALUADOR).activo(true).emailVerificado(true)
                .identidadVerificada(true).nombre("Eva")
                .permisos(EnumSet.of(Permiso.PROGRAMAS_VER)).build();
        LoginRequest req = new LoginRequest();
        req.setCorreo("eva4@correo.com");
        req.setContrasena("clave1234");

        when(usuarioRepository.findByCorreo("eva4@correo.com")).thenReturn(Optional.of(usuario));
        when(codificadorContrasena.coincide("clave1234", "HASH")).thenReturn(true);
        when(generadorToken.generarToken(any(), any(), any(), any())).thenReturn("tok");

        autenticacion.login(req);

        verify(generadorToken).generarToken(eq(7L), eq(RolUsuario.EVALUADOR), eq(Set.of(Permiso.PROGRAMAS_VER)), any());
    }

    @Test
    @DisplayName("obtenerCarnet devuelve el archivo cuando existe en disco")
    void obtenerCarnet_archivoExiste_devuelveRecurso() throws Exception {
        Path carpeta = carpetaSubidas.resolve("usuario-7");
        Files.createDirectories(carpeta);
        Files.writeString(carpeta.resolve("carnet-anverso.jpg"), "contenido");
        Usuario usuario = Usuario.builder().id(7L).rutaCarnetAnverso("usuario-7/carnet-anverso.jpg").build();
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario));

        ArchivoDescargable archivo = identidad.obtenerCarnet(7L, true);

        assertThat(archivo.getNombreArchivo()).isEqualTo("carnet-anverso.jpg");
    }

    @Test
    @DisplayName("obtenerCarnet lanza excepción si el usuario no tiene esa foto cargada")
    void obtenerCarnet_sinRuta_lanzaExcepcion() {
        Usuario usuario = Usuario.builder().id(7L).build();
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> identidad.obtenerCarnet(7L, true))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("verificarIdentidad marca la cuenta como verificada cuando tiene las dos fotos")
    void verificarIdentidad_conFotos_marcaVerificada() {
        Usuario usuario = Usuario.builder().id(7L)
                .rutaCarnetAnverso("usuario-7/carnet-anverso.jpg")
                .rutaCarnetReverso("usuario-7/carnet-reverso.jpg")
                .identidadVerificada(false).build();
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse res = identidad.verificarIdentidad(7L, new MedicionRevision(40, true));

        assertThat(res.getIdentidadVerificada()).isTrue();
        verify(tiempoRepository).save(argThat(t -> t.getSegundos() == 40 && t.isConOcr()));
    }

    @Test
    @DisplayName("verificarIdentidad lanza excepción si faltan las fotos del carnet")
    void verificarIdentidad_sinFotos_lanzaExcepcion() {
        Usuario usuario = Usuario.builder().id(7L).build();
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> identidad.verificarIdentidad(7L, new MedicionRevision(40, true)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("faltan");
        verify(usuarioRepository, never()).save(any());
    }

    // Rechazar la identidad no deja un estado "rechazada" guardado: se
    // considera un intento de falsificación, así que se da de baja la cuenta
    // completa (y todas sus postulaciones, documentos, respuestas y
    // evaluaciones) y se le avisa por correo.
    @Test
    @DisplayName("rechazarIdentidad elimina la cuenta, sus postulaciones y envía el correo")
    void rechazarIdentidad_eliminaCuentaYEnviaCorreo() {
        Usuario usuario = Usuario.builder().id(7L).correo("ana@correo.com").nombre("Ana").build();
        Postulacion postulacion = Postulacion.builder().id(50L).usuario(usuario).build();
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario));
        when(postulacionRepository.findByUsuarioId(7L)).thenReturn(List.of(postulacion));
        when(evaluacionRepository.findByPostulacionId(50L)).thenReturn(Optional.empty());
        when(respuestaPostulacionRepository.findByPostulacionId(50L)).thenReturn(List.of());
        when(documentoRepository.findByPostulacionId(50L)).thenReturn(List.of());

        identidad.rechazarIdentidad(7L, new MedicionRevision(null, false));

        verify(postulacionRepository).deleteAll(List.of(postulacion));
        verify(usuarioRepository).delete(usuario);
        verify(emailService).enviarRechazoIdentidad("ana@correo.com", "Ana");
    }

    @Test
    @DisplayName("listarPendientesIdentidad devuelve solo las cuentas sin identidad verificada")
    void listarPendientesIdentidad_filtraSoloNoVerificados() {
        Usuario verificado = Usuario.builder().id(1L).identidadVerificada(true).build();
        Usuario pendiente = Usuario.builder().id(2L).identidadVerificada(false).build();
        Usuario legacySinDato = Usuario.builder().id(3L).identidadVerificada(null).build();
        when(usuarioRepository.findAllConUbicacion()).thenReturn(List.of(verificado, pendiente, legacySinDato));

        List<UsuarioResponse> res = identidad.listarPendientesIdentidad();

        assertThat(res).extracting(UsuarioResponse::getId).containsExactlyInAnyOrder(2L, 3L);
    }

    // No es rechazarIdentidad: esta es una baja administrativa normal (sin
    // correo de aviso), para cuentas que ya no corresponde que existan.
    @Test
    @DisplayName("eliminar borra la cuenta y sus postulaciones, sin enviar correo")
    void eliminar_postulante_eliminaCuentaYPostulaciones() {
        Usuario usuario = Usuario.builder().id(8L).rol(RolUsuario.POSTULANTE).build();
        Postulacion postulacion = Postulacion.builder().id(60L).usuario(usuario).build();
        when(usuarioRepository.findById(8L)).thenReturn(Optional.of(usuario));
        when(evaluacionRepository.existsByEvaluadorId(8L)).thenReturn(false);
        when(postulacionRepository.findByUsuarioId(8L)).thenReturn(List.of(postulacion));
        when(evaluacionRepository.findByPostulacionId(60L)).thenReturn(Optional.empty());
        when(respuestaPostulacionRepository.findByPostulacionId(60L)).thenReturn(List.of());
        when(documentoRepository.findByPostulacionId(60L)).thenReturn(List.of());

        service.eliminar(8L);

        verify(postulacionRepository).deleteAll(List.of(postulacion));
        verify(usuarioRepository).delete(usuario);
        verify(emailService, never()).enviarRechazoIdentidad(any(), any());
    }

    @Test
    @DisplayName("eliminar rechaza si el usuario ya registró evaluaciones como evaluador")
    void eliminar_evaluadorConEvaluaciones_lanzaExcepcion() {
        Usuario evaluador = Usuario.builder().id(9L).rol(RolUsuario.EVALUADOR).build();
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(evaluador));
        when(evaluacionRepository.existsByEvaluadorId(9L)).thenReturn(true);

        assertThatThrownBy(() -> service.eliminar(9L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Desactíva");
        verify(usuarioRepository, never()).delete(any());
    }

    @Test
    @DisplayName("eliminar rechaza borrar al último administrador activo")
    void eliminar_ultimoAdminActivo_lanzaExcepcion() {
        Usuario admin = Usuario.builder().id(1L).rol(RolUsuario.ADMIN).activo(true).build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarioRepository.countByRolAndActivoTrue(RolUsuario.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.eliminar(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("administrador");
        verify(usuarioRepository, never()).delete(any());
    }

    @Test
    @DisplayName("eliminar borra también del disco el carnet y los documentos, pero no intenta borrar un enlace")
    void eliminar_borraArchivosDelDisco() throws Exception {
        Path carnet = java.nio.file.Files.createDirectories(carpetaSubidas.resolve("usuario-8")).resolve("carnet-anverso.jpg");
        Path documento = java.nio.file.Files.createDirectories(carpetaSubidas.resolve("postulacion-60")).resolve("cv.pdf");
        java.nio.file.Files.write(carnet, JPEG_VALIDO);
        java.nio.file.Files.write(documento, JPEG_VALIDO);
        Usuario usuario = Usuario.builder().id(8L).rol(RolUsuario.POSTULANTE).rutaCarnetAnverso("usuario-8/carnet-anverso.jpg").build();
        when(usuarioRepository.findById(8L)).thenReturn(Optional.of(usuario));
        when(postulacionRepository.findByUsuarioId(8L)).thenReturn(List.of(Postulacion.builder().id(60L).usuario(usuario).build()));
        when(documentoRepository.findByPostulacionId(60L)).thenReturn(List.of(
                Documento.builder().tipo(TipoDocumento.PDF).rutaArchivo("postulacion-60/cv.pdf").build(),
                Documento.builder().tipo(TipoDocumento.ENLACE).rutaArchivo("https://ejemplo.com/cv").build()));

        service.eliminar(8L);

        assertThat(carnet).doesNotExist();
        assertThat(documento).doesNotExist();
        verify(usuarioRepository).delete(usuario);
    }

    @Test
    @DisplayName("obtenerPorId: un evaluador restringido ve su perfil y a quien postuló a su programa, no al resto")
    void obtenerPorId_evaluadorRestringido() {
        var auth = new UsernamePasswordAuthenticationToken("9", null, List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR")));
        auth.setDetails(Set.of(2L));
        SecurityContextHolder.getContext().setAuthentication(auth);
        try {
            for (long id : List.of(7L, 8L, 9L)) {
                when(usuarioRepository.findById(id)).thenReturn(Optional.of(Usuario.builder().id(id).build()));
            }
            when(postulacionRepository.findByUsuarioId(7L)).thenReturn(List.of(Postulacion.builder().programa(Programa.builder().id(2L).build()).build()));
            when(postulacionRepository.findByUsuarioId(8L)).thenReturn(List.of(Postulacion.builder().programa(Programa.builder().id(3L).build()).build()));

            assertThat(service.obtenerPorId(9L).getId()).isEqualTo(9L);
            assertThat(service.obtenerPorId(7L).getId()).isEqualTo(7L);
            assertThatThrownBy(() -> service.obtenerPorId(8L)).isInstanceOf(AccessDeniedException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
