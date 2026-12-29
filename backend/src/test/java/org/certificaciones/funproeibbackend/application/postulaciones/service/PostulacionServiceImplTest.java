package org.certificaciones.funproeibbackend.application.postulaciones.service;

import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.PostulacionRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.PostulacionResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.mockito.ArgumentCaptor;
import org.certificaciones.funproeibbackend.domain.model.HistorialEstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.HistorialEstadoPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.EvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPrograma;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoPrograma;
import org.certificaciones.funproeibbackend.domain.repository.ListaNegraRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.infrastructure.security.AccesoProgramaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PostulacionService - reglas de negocio de postulación")
class PostulacionServiceImplTest {

    @Mock private PostulacionRepository postulacionRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private ProgramaRepository programaRepository;
    @Mock private ListaNegraRepository listaNegraRepository;
    // CALLS_REAL_METHODS: sin autenticación en el contexto de la prueba, el
    // comportamiento real es "no restringe nada" (ver AccesoProgramaService),
    // así que las pruebas que no son específicamente de esta restricción
    // siguen funcionando igual que antes de que existiera.
    @Mock(answer = Answers.CALLS_REAL_METHODS) private AccesoProgramaService accesoPrograma;

    @Mock private EvaluacionRepository evaluacionRepository;
    @Mock private HistorialEstadoPostulacionRepository historialRepository;
    @Mock private PostulacionCompletitudService completitudService;
    @Mock private EmailService emailService;
    private PostulacionServiceImpl service;

    private Usuario usuario;
    private Programa programa;
    private PostulacionRequest request;

    @BeforeEach
    void setUp() {
        var transiciones = new TransicionPostulacionService(postulacionRepository, historialRepository, usuarioRepository, () -> Optional.of(1L));
        service = new PostulacionServiceImpl(postulacionRepository, usuarioRepository, programaRepository, listaNegraRepository,
                accesoPrograma, evaluacionRepository, historialRepository, transiciones, completitudService, emailService);
        usuario = Usuario.builder().id(1L).ci("123456").nombre("Juan").apellidoPaterno("Mamani").build();
        programa = Programa.builder().id(2L).nombre("Diplomado EIB")
                .estado(EstadoPrograma.ABIERTO).cuposDisponibles(10)
                .fechaInicio(LocalDate.now().minusMonths(1)).fechaFin(LocalDate.now().plusMonths(2))
                .build();
        request = new PostulacionRequest();
        request.setIdUsuario(1L);
        request.setIdPrograma(2L);
        ReflectionTestUtils.setField(service, "telefonoContacto", "+591 4 000-0000");
    }

    @Test
    @DisplayName("Crea la postulación en estado INCOMPLETA cuando todo es válido")
    void crear_exito_estadoIncompleta() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);
        when(postulacionRepository.existsByUsuarioIdAndProgramaId(1L, 2L)).thenReturn(false);
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        PostulacionResponse res = service.crear(request);

        assertThat(res.getEstado()).isEqualTo(EstadoPostulacion.INCOMPLETA);
        assertThat(res.getNombrePostulante()).isEqualTo("Juan Mamani");
        verify(postulacionRepository).save(any(Postulacion.class));
    }

    @Test
    @DisplayName("Rechaza si el postulante está en lista negra")
    void crear_listaNegra_lanzaExcepcion() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(true);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("lista negra");
        verify(postulacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza si el programa no está ABIERTO y todavía no inició (BORRADOR a futuro)")
    void crear_programaNoAbierto_lanzaExcepcion() {
        programa.setEstado(EstadoPrograma.BORRADOR);
        programa.setFechaInicio(LocalDate.now().plusMonths(1));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no está abierto")
                .hasMessageContaining("+591 4 000-0000");
    }

    @Test
    @DisplayName("Rechaza con mensaje \"ya inició\" si el programa no está ABIERTO y su fecha de inicio ya pasó")
    void crear_programaYaIniciado_mensajeYaInicio() {
        programa.setEstado(EstadoPrograma.ACTIVO);
        programa.setFechaInicio(LocalDate.now().minusDays(3));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya inició")
                .hasMessageContaining("+591 4 000-0000");
    }

    @Test
    @DisplayName("Rechaza si no hay cupos disponibles (cuposDisponibles en 0)")
    void crear_sinCupos_lanzaExcepcion() {
        programa.setCuposDisponibles(0);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cupos")
                .hasMessageContaining("+591 4 000-0000");
    }

    @Test
    @DisplayName("Rechaza si ya hay tantas postulaciones activas como cupos, aunque cuposDisponibles sea mayor a 0")
    void crear_cuposLlenosPorPostulacionesActivas_lanzaExcepcion() {
        programa.setCuposDisponibles(5);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);
        when(postulacionRepository.countByProgramaIdAndEstadoNotIn(2L,
                List.of(EstadoPostulacion.RECHAZADA, EstadoPostulacion.BLOQUEADA))).thenReturn(5L);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cupos")
                .hasMessageContaining("+591 4 000-0000");
        verify(postulacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Las postulaciones rechazadas/bloqueadas no cuentan para el cupo (la consulta ya las excluye)")
    void crear_consultaCuposExcluyeRechazadasYBloqueadas() {
        programa.setCuposDisponibles(5);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);
        when(postulacionRepository.countByProgramaIdAndEstadoNotIn(2L,
                List.of(EstadoPostulacion.RECHAZADA, EstadoPostulacion.BLOQUEADA))).thenReturn(4L);
        when(postulacionRepository.existsByUsuarioIdAndProgramaId(1L, 2L)).thenReturn(false);
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        PostulacionResponse res = service.crear(request);

        assertThat(res.getEstado()).isEqualTo(EstadoPostulacion.INCOMPLETA);
        verify(postulacionRepository).countByProgramaIdAndEstadoNotIn(2L,
                List.of(EstadoPostulacion.RECHAZADA, EstadoPostulacion.BLOQUEADA));
    }

    @Test
    @DisplayName("Rechaza si el usuario ya postuló al mismo programa")
    void crear_duplicado_lanzaExcepcion() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);
        when(postulacionRepository.existsByUsuarioIdAndProgramaId(1L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya tiene una postulación");
    }

    @Test
    @DisplayName("Rechaza postular a un diplomado si ya está cursando otro")
    void crear_yaCursandoOtroDiplomado_lanzaExcepcion() {
        programa.setTipo(TipoPrograma.DIPLOMADO);
        Programa diplomadoEnCurso = Programa.builder().id(9L).nombre("Diplomado en Lenguas Originarias")
                .tipo(TipoPrograma.DIPLOMADO).fechaFin(LocalDate.now().plusMonths(2)).build();
        Postulacion postulacionPrevia = Postulacion.builder().id(50L).usuario(usuario).programa(diplomadoEnCurso)
                .estado(EstadoPostulacion.ACEPTADA).build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);
        when(postulacionRepository.existsByUsuarioIdAndProgramaId(1L, 2L)).thenReturn(false);
        when(postulacionRepository.findByUsuarioIdAndEstadoAndProgramaTipo(1L, EstadoPostulacion.ACEPTADA, TipoPrograma.DIPLOMADO))
                .thenReturn(List.of(postulacionPrevia));

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya estás cursando")
                .hasMessageContaining("Diplomado en Lenguas Originarias");
        verify(postulacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza postular a un diplomado si ya completó otro")
    void crear_yaCompletoOtroDiplomado_lanzaExcepcion() {
        programa.setTipo(TipoPrograma.DIPLOMADO);
        Programa diplomadoTerminado = Programa.builder().id(9L).nombre("Diplomado en Gestión Cultural")
                .tipo(TipoPrograma.DIPLOMADO).fechaFin(LocalDate.now().minusMonths(1)).build();
        Postulacion postulacionPrevia = Postulacion.builder().id(50L).usuario(usuario).programa(diplomadoTerminado)
                .estado(EstadoPostulacion.ACEPTADA).build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);
        when(postulacionRepository.existsByUsuarioIdAndProgramaId(1L, 2L)).thenReturn(false);
        when(postulacionRepository.findByUsuarioIdAndEstadoAndProgramaTipo(1L, EstadoPostulacion.ACEPTADA, TipoPrograma.DIPLOMADO))
                .thenReturn(List.of(postulacionPrevia));

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya completaste")
                .hasMessageContaining("Diplomado en Gestión Cultural");
        verify(postulacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Permite postular a un diplomado si no tiene diplomados aceptados previos")
    void crear_diplomadoSinPrevios_permiteCrear() {
        programa.setTipo(TipoPrograma.DIPLOMADO);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);
        when(postulacionRepository.existsByUsuarioIdAndProgramaId(1L, 2L)).thenReturn(false);
        when(postulacionRepository.findByUsuarioIdAndEstadoAndProgramaTipo(1L, EstadoPostulacion.ACEPTADA, TipoPrograma.DIPLOMADO))
                .thenReturn(List.of());
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        PostulacionResponse res = service.crear(request);

        assertThat(res.getEstado()).isEqualTo(EstadoPostulacion.INCOMPLETA);
    }

    @Test
    @DisplayName("Registra el aprovechamiento de una postulación aceptada en un programa ya finalizado")
    void registrarAprovechamiento_programaFinalizado_actualizaEstado() {
        programa.setFechaFin(LocalDate.now().minusDays(1));
        Postulacion aceptada = Postulacion.builder().id(5L).usuario(usuario).programa(programa)
                .estado(EstadoPostulacion.ACEPTADA).build();
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(aceptada));
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        PostulacionResponse res = service.registrarAprovechamiento(5L, EstadoAprovechamiento.APROBADO);

        assertThat(res.getEstadoAprovechamiento()).isEqualTo(EstadoAprovechamiento.APROBADO);
    }

    @Test
    @DisplayName("Rechaza registrar aprovechamiento si la postulación no está ACEPTADA")
    void registrarAprovechamiento_noAceptada_lanzaExcepcion() {
        Postulacion pendiente = Postulacion.builder().id(5L).usuario(usuario).programa(programa)
                .estado(EstadoPostulacion.PENDIENTE).build();
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(pendiente));

        assertThatThrownBy(() -> service.registrarAprovechamiento(5L, EstadoAprovechamiento.APROBADO))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ACEPTADAS");
        verify(postulacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Permite registrar aprobado/reprobado el mismo día en que el programa finaliza")
    void registrarAprovechamiento_programaFinalizaHoy_permiteRegistrar() {
        programa.setFechaFin(LocalDate.now());
        Postulacion aceptada = Postulacion.builder().id(5L).usuario(usuario).programa(programa)
                .estado(EstadoPostulacion.ACEPTADA).build();
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(aceptada));
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        PostulacionResponse res = service.registrarAprovechamiento(5L, EstadoAprovechamiento.APROBADO);

        assertThat(res.getEstadoAprovechamiento()).isEqualTo(EstadoAprovechamiento.APROBADO);
    }

    @Test
    @DisplayName("Rechaza registrar aprovechamiento si el programa todavía no finalizó")
    void registrarAprovechamiento_programaEnCurso_lanzaExcepcion() {
        programa.setFechaFin(LocalDate.now().plusMonths(1));
        Postulacion aceptada = Postulacion.builder().id(5L).usuario(usuario).programa(programa)
                .estado(EstadoPostulacion.ACEPTADA).build();
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(aceptada));

        assertThatThrownBy(() -> service.registrarAprovechamiento(5L, EstadoAprovechamiento.APROBADO))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("antes de que finalice");
        verify(postulacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Permite registrar un abandono aunque el programa todavía esté en curso")
    void registrarAprovechamiento_abandonoConProgramaEnCurso_permiteRegistrar() {
        programa.setFechaFin(LocalDate.now().plusMonths(1));
        Postulacion aceptada = Postulacion.builder().id(5L).usuario(usuario).programa(programa)
                .estado(EstadoPostulacion.ACEPTADA).build();
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(aceptada));
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        PostulacionResponse res = service.registrarAprovechamiento(5L, EstadoAprovechamiento.ABANDONO);

        assertThat(res.getEstadoAprovechamiento()).isEqualTo(EstadoAprovechamiento.ABANDONO);
    }

    @Test
    @DisplayName("No aplica la restricción de diplomado previo a talleres o cursos")
    void crear_taller_noValidaDiplomadoPrevio() {
        programa.setTipo(TipoPrograma.TALLER);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(false);
        when(postulacionRepository.existsByUsuarioIdAndProgramaId(1L, 2L)).thenReturn(false);
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        PostulacionResponse res = service.crear(request);

        assertThat(res.getEstado()).isEqualTo(EstadoPostulacion.INCOMPLETA);
        verify(postulacionRepository, never()).findByUsuarioIdAndEstadoAndProgramaTipo(any(), any(), any());
    }

    // --- Restricción por programas asignados a un evaluador (ver AccesoProgramaService) ---

    @AfterEach
    void limpiarContextoSeguridad() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarComoEvaluador(Set<Long> programasAsignados) {
        var auth = new UsernamePasswordAuthenticationToken(
                "9", null, List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR")));
        auth.setDetails(programasAsignados);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("listarPorPrograma rechaza a un evaluador restringido a otros programas")
    void listarPorPrograma_evaluadorSinAcceso_lanzaExcepcion() {
        autenticarComoEvaluador(Set.of(5L));

        assertThatThrownBy(() -> service.listarPorPrograma(2L))
                .isInstanceOf(AccessDeniedException.class);
        verify(postulacionRepository, never()).findByProgramaId(any());
    }

    @Test
    @DisplayName("listarPorPrograma permite a un evaluador restringido ver su propio programa asignado")
    void listarPorPrograma_evaluadorConAcceso_permite() {
        autenticarComoEvaluador(Set.of(2L));
        when(postulacionRepository.findByProgramaId(2L)).thenReturn(List.of());

        assertThat(service.listarPorPrograma(2L)).isEmpty();
    }

    @Test
    @DisplayName("listarPorEstado recorta la cola a los programas asignados de un evaluador restringido")
    void listarPorEstado_evaluadorRestringido_filtraPorProgramasAsignados() {
        Programa otroPrograma = Programa.builder().id(7L).build();
        Postulacion deSuPrograma = Postulacion.builder().id(1L).usuario(usuario).programa(programa)
                .estado(EstadoPostulacion.PENDIENTE).estadoAprovechamiento("PENDIENTE").build();
        Postulacion deOtroPrograma = Postulacion.builder().id(2L).usuario(usuario).programa(otroPrograma)
                .estado(EstadoPostulacion.PENDIENTE).estadoAprovechamiento("PENDIENTE").build();
        when(postulacionRepository.findByEstado(EstadoPostulacion.PENDIENTE)).thenReturn(List.of(deSuPrograma, deOtroPrograma));
        autenticarComoEvaluador(Set.of(2L));

        List<PostulacionResponse> res = service.listarPorEstado(EstadoPostulacion.PENDIENTE);

        assertThat(res).extracting(PostulacionResponse::getId).containsExactly(1L);
    }

    @Test
    @DisplayName("cambiarEstado rechaza a un evaluador restringido a otros programas")
    void cambiarEstado_evaluadorSinAcceso_lanzaExcepcion() {
        Postulacion postulacion = Postulacion.builder().id(1L).usuario(usuario).programa(programa)
                .estado(EstadoPostulacion.PENDIENTE).estadoAprovechamiento("PENDIENTE").build();
        when(postulacionRepository.findByIdParaActualizar(1L)).thenReturn(Optional.of(postulacion));
        autenticarComoEvaluador(Set.of(5L));

        assertThatThrownBy(() -> service.cambiarEstado(1L, EstadoPostulacion.ACEPTADA, null))
                .isInstanceOf(AccessDeniedException.class);
        verify(postulacionRepository, never()).save(any());
    }

    // --- Decisiones sobre el estado ---

    private Postulacion enEstado(EstadoPostulacion estado) {
        Postulacion p = Postulacion.builder().id(5L).usuario(usuario).programa(programa).estado(estado).build();
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(p));
        return p;
    }

    @Test
    @DisplayName("Aceptar una EVALUADA guarda quién lo hizo, desde qué estado y por qué")
    void cambiarEstado_aceptar_registraHistorial() {
        enEstado(EstadoPostulacion.EVALUADA);
        when(postulacionRepository.save(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        assertThat(service.cambiarEstado(5L, EstadoPostulacion.ACEPTADA, " Buen puntaje ").getEstado()).isEqualTo(EstadoPostulacion.ACEPTADA);

        ArgumentCaptor<HistorialEstadoPostulacion> fila = ArgumentCaptor.forClass(HistorialEstadoPostulacion.class);
        verify(historialRepository).save(fila.capture());
        assertThat(fila.getValue().getEstadoAnterior()).isEqualTo("EVALUADA");
        assertThat(fila.getValue().getEstadoNuevo()).isEqualTo("ACEPTADA");
        assertThat(fila.getValue().getNombreUsuario()).isEqualTo("Juan Mamani");
        assertThat(fila.getValue().getMotivo()).isEqualTo("Buen puntaje");
    }

    @Test
    @DisplayName("No se puede aceptar sin evaluar, ni marcar a mano un estado que solo produce el sistema")
    void cambiarEstado_saltosInvalidos_lanzaExcepcion() {
        enEstado(EstadoPostulacion.PENDIENTE);

        for (EstadoPostulacion destino : List.of(EstadoPostulacion.ACEPTADA, EstadoPostulacion.EVALUADA, EstadoPostulacion.BLOQUEADA, EstadoPostulacion.INCOMPLETA)) {
            assertThatThrownBy(() -> service.cambiarEstado(5L, destino, null)).isInstanceOf(BusinessException.class);
        }
        verifyNoInteractions(historialRepository);
    }

    @Test
    @DisplayName("Una RECHAZADA sin evaluación no puede reabrirse como EVALUADA")
    void cambiarEstado_reabrirSinEvaluacion_lanzaExcepcion() {
        enEstado(EstadoPostulacion.RECHAZADA);
        assertThatThrownBy(() -> service.cambiarEstado(5L, EstadoPostulacion.EVALUADA, null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("INCOMPLETA");
    }

    @Test
    @DisplayName("Reabrir una RECHAZADA vuelve a ocupar cupo: se rechaza si el programa está lleno")
    void cambiarEstado_reabrirSinCupo_lanzaExcepcion() {
        enEstado(EstadoPostulacion.RECHAZADA);
        when(evaluacionRepository.existsByPostulacionId(5L)).thenReturn(true);
        when(programaRepository.findByIdParaActualizar(2L)).thenReturn(Optional.of(programa));
        when(postulacionRepository.countByProgramaIdAndEstadoNotIn(eq(2L), any())).thenReturn(10L);
        assertThatThrownBy(() -> service.cambiarEstado(5L, EstadoPostulacion.EVALUADA, null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("cupos");
    }

    @Test
    @DisplayName("Una BLOQUEADA no se reabre mientras el postulante siga en la lista negra")
    void cambiarEstado_reabrirEnListaNegra_lanzaExcepcion() {
        enEstado(EstadoPostulacion.BLOQUEADA);
        when(listaNegraRepository.existsByCiPostulanteAndActivoTrue("123456")).thenReturn(true);
        assertThatThrownBy(() -> service.cambiarEstado(5L, EstadoPostulacion.INCOMPLETA, null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("lista negra");
    }

    @Test
    @DisplayName("Avisa por correo al aceptar o rechazar, y no al reabrir")
    void cambiarEstado_avisaSoloLaDecision() {
        usuario.setCorreo("juan@correo.com");

        enEstado(EstadoPostulacion.EVALUADA);
        service.cambiarEstado(5L, EstadoPostulacion.ACEPTADA, null);
        verify(emailService).enviarDecisionPostulacion("juan@correo.com", "Juan", "Diplomado EIB", true);

        enEstado(EstadoPostulacion.PENDIENTE);
        service.cambiarEstado(5L, EstadoPostulacion.RECHAZADA, "Motivo interno");
        verify(emailService).enviarDecisionPostulacion("juan@correo.com", "Juan", "Diplomado EIB", false);

        enEstado(EstadoPostulacion.ACEPTADA);
        when(evaluacionRepository.existsByPostulacionId(5L)).thenReturn(true);
        service.cambiarEstado(5L, EstadoPostulacion.EVALUADA, null);
        verifyNoMoreInteractions(emailService);
    }

    @Test
    @DisplayName("Un cambio de estado inválido no envía ningún correo")
    void cambiarEstado_invalido_noAvisa() {
        enEstado(EstadoPostulacion.PENDIENTE);
        assertThatThrownBy(() -> service.cambiarEstado(5L, EstadoPostulacion.ACEPTADA, null)).isInstanceOf(BusinessException.class);
        verifyNoInteractions(emailService);
    }
}
