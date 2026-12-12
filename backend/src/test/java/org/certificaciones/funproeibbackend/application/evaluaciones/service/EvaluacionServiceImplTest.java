package org.certificaciones.funproeibbackend.application.evaluaciones.service;

import org.certificaciones.funproeibbackend.application.evaluaciones.dto.DetalleEvaluacionRequest;
import org.certificaciones.funproeibbackend.application.evaluaciones.dto.EvaluacionRequest;
import org.certificaciones.funproeibbackend.application.evaluaciones.dto.EvaluacionResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.service.TransicionPostulacionService;
import org.certificaciones.funproeibbackend.domain.repository.HistorialEstadoPostulacionRepository;
import org.certificaciones.funproeibbackend.application.port.UsuarioActual;
import org.springframework.test.util.ReflectionTestUtils;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.*;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.CriterioEvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.DetalleEvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.EvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.infrastructure.security.AccesoProgramaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("EvaluacionService - evaluación con los 6 criterios estandarizados")
class EvaluacionServiceImplTest {

    @Mock private EvaluacionRepository evaluacionRepository;
    @Mock private DetalleEvaluacionRepository detalleRepository;
    @Mock private PostulacionRepository postulacionRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private CriterioEvaluacionRepository criterioRepository;
    // Sin stubear a propósito: por default Mockito devuelve listas vacías,
    // o sea "sin requisitos obligatorios" -> la verificación queda satisfecha
    // vacuamente y no afecta a los tests existentes de esta clase.
    @Mock private ReqDocumentoRepository reqDocumentoRepository;
    @Mock private DocumentoRepository documentoRepository;
    // CALLS_REAL_METHODS: sin autenticación en el contexto de la prueba, el
    // comportamiento real es "no restringe nada" (ver AccesoProgramaService).
    @Mock(answer = Answers.CALLS_REAL_METHODS) private AccesoProgramaService accesoPrograma;

    @Mock private HistorialEstadoPostulacionRepository historialRepository;
    private EvaluacionServiceImpl service;

    private Programa programa;
    private Usuario postulante;
    private Usuario evaluador;
    private Postulacion postulacion;
    private List<CriterioEvaluacion> criterios;
    private EvaluacionRequest request;

    @BeforeEach
    void setUp() {
        // La sesión abierta es la del usuario 9: la evaluación queda a su nombre, no al de un id enviado por el cliente.
        UsuarioActual sesion = () -> Optional.of(9L);
        var transiciones = new TransicionPostulacionService(postulacionRepository, historialRepository, usuarioRepository, sesion);
        service = new EvaluacionServiceImpl(evaluacionRepository, detalleRepository, postulacionRepository, usuarioRepository,
                criterioRepository, reqDocumentoRepository, documentoRepository, accesoPrograma, sesion, transiciones);
        programa = Programa.builder().id(2L).nombre("Diplomado EIB").build();
        postulante = Usuario.builder().id(1L).nombre("Juan").apellidoPaterno("Mamani").build();
        evaluador = Usuario.builder().id(9L).nombre("Evaluador").apellidoPaterno("Admin").build();
        postulacion = Postulacion.builder().id(5L).programa(programa).usuario(postulante)
                .estado(EstadoPostulacion.PENDIENTE).build();

        // Los 6 criterios estandarizados fijos (ver CriterioEvaluacionDataInitializer)
        criterios = new ArrayList<>();
        int[] puntajes = {8, 7, 9, 6, 10, 5}; // suma = 45
        List<DetalleEvaluacionRequest> detalles = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            long id = 20L + i;
            CriterioEvaluacion c = CriterioEvaluacion.builder().id(id).orden(i + 1)
                    .nombreCriterio("Criterio " + (i + 1)).build();
            criterios.add(c);

            DetalleEvaluacionRequest d = new DetalleEvaluacionRequest();
            d.setIdCriterio(id);
            d.setPuntaje(puntajes[i]);
            detalles.add(d);
        }

        request = new EvaluacionRequest();
        request.setIdPostulacion(5L);
        request.setObservaciones("Buen perfil");
        request.setDetalles(detalles);
    }

    private void mockCriteriosCompletos() {
        when(criterioRepository.findByActivoTrueOrderByOrdenAsc()).thenReturn(criterios);
        for (CriterioEvaluacion c : criterios) {
            when(criterioRepository.findById(c.getId())).thenReturn(Optional.of(c));
        }
    }

    @Test
    @DisplayName("Normaliza el puntaje sobre 100 con 6 criterios: (8+7+9+6+10+5)*100/60 = 75.00/100")
    void evaluar_calculaPuntajeTotal() {
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(evaluacionRepository.existsByPostulacionId(5L)).thenReturn(false);
        mockCriteriosCompletos();
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(evaluador));
        when(evaluacionRepository.save(any(Evaluacion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionResponse res = service.evaluar(request);

        assertThat(res.getPuntajeTotal()).isEqualByComparingTo("75.00");
        assertThat(res.getPuntajeMaximo()).isEqualTo(100);
        assertThat(res.getDetalles()).hasSize(6);
        assertThat(res.getIdEvaluador()).isEqualTo(9L);
    }

    @Test
    @DisplayName("Con 5 criterios activos (uno desactivado), un puntaje perfecto da exactamente 100.00")
    void evaluar_cincoCriteriosActivos_puntajePerfectoDaCien() {
        List<CriterioEvaluacion> cincoCriterios = criterios.subList(0, 5);
        List<DetalleEvaluacionRequest> detallesPerfectos = cincoCriterios.stream().map(c -> {
            DetalleEvaluacionRequest d = new DetalleEvaluacionRequest();
            d.setIdCriterio(c.getId());
            d.setPuntaje(10);
            return d;
        }).toList();
        request.setDetalles(detallesPerfectos);

        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(evaluacionRepository.existsByPostulacionId(5L)).thenReturn(false);
        when(criterioRepository.findByActivoTrueOrderByOrdenAsc()).thenReturn(cincoCriterios);
        for (CriterioEvaluacion c : cincoCriterios) {
            when(criterioRepository.findById(c.getId())).thenReturn(Optional.of(c));
        }
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(evaluador));
        when(evaluacionRepository.save(any(Evaluacion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionResponse res = service.evaluar(request);

        assertThat(res.getPuntajeTotal()).isEqualByComparingTo("100.00");
        assertThat(res.getPuntajeMaximo()).isEqualTo(100);
    }

    @Test
    @DisplayName("Con los 6 criterios activos, un puntaje perfecto también da exactamente 100.00")
    void evaluar_seisCriteriosActivos_puntajePerfectoDaCien() {
        List<DetalleEvaluacionRequest> detallesPerfectos = criterios.stream().map(c -> {
            DetalleEvaluacionRequest d = new DetalleEvaluacionRequest();
            d.setIdCriterio(c.getId());
            d.setPuntaje(10);
            return d;
        }).toList();
        request.setDetalles(detallesPerfectos);

        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(evaluacionRepository.existsByPostulacionId(5L)).thenReturn(false);
        mockCriteriosCompletos();
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(evaluador));
        when(evaluacionRepository.save(any(Evaluacion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionResponse res = service.evaluar(request);

        assertThat(res.getPuntajeTotal()).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("Tras evaluar, la postulación pasa a estado EVALUADA")
    void evaluar_cambiaEstadoAEvaluada() {
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(evaluacionRepository.existsByPostulacionId(5L)).thenReturn(false);
        mockCriteriosCompletos();
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(evaluador));
        when(evaluacionRepository.save(any(Evaluacion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        service.evaluar(request);

        ArgumentCaptor<Postulacion> captor = ArgumentCaptor.forClass(Postulacion.class);
        verify(postulacionRepository).save(captor.capture());
        assertThat(captor.getValue().getEstado()).isEqualTo(EstadoPostulacion.EVALUADA);
    }

    @Test
    @DisplayName("Rechaza evaluar una postulación que no está PENDIENTE")
    void evaluar_postulacionNoPendiente_lanzaExcepcion() {
        ReflectionTestUtils.setField(postulacion, "estado", EstadoPostulacion.INCOMPLETA);
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));

        assertThatThrownBy(() -> service.evaluar(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("PENDIENTE");
        verify(evaluacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza si la postulación ya fue evaluada")
    void evaluar_yaEvaluada_lanzaExcepcion() {
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(evaluacionRepository.existsByPostulacionId(5L)).thenReturn(true);

        assertThatThrownBy(() -> service.evaluar(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya tiene una evaluación");
    }

    @Test
    @DisplayName("Rechaza si falta calificar alguno de los 6 criterios estandarizados")
    void evaluar_faltaCriterio_lanzaExcepcion() {
        request.setDetalles(request.getDetalles().subList(0, 5)); // solo 5 de 6
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(evaluacionRepository.existsByPostulacionId(5L)).thenReturn(false);
        when(criterioRepository.findByActivoTrueOrderByOrdenAsc()).thenReturn(criterios);

        assertThatThrownBy(() -> service.evaluar(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("6 criterios");
        verify(evaluacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza si se califica el mismo criterio dos veces")
    void evaluar_criterioDuplicado_lanzaExcepcion() {
        DetalleEvaluacionRequest duplicado = new DetalleEvaluacionRequest();
        duplicado.setIdCriterio(request.getDetalles().get(0).getIdCriterio());
        duplicado.setPuntaje(3);
        List<DetalleEvaluacionRequest> conDuplicado = new ArrayList<>(request.getDetalles().subList(0, 5));
        conDuplicado.add(duplicado);
        request.setDetalles(conDuplicado);

        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(evaluacionRepository.existsByPostulacionId(5L)).thenReturn(false);
        when(criterioRepository.findByActivoTrueOrderByOrdenAsc()).thenReturn(criterios);

        assertThatThrownBy(() -> service.evaluar(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("más de una vez");
    }

    @Test
    @DisplayName("actualizar corrige los puntajes de una evaluación ya guardada, aunque la postulación esté EVALUADA")
    void actualizar_postulacionEvaluada_recalculaPuntaje() {
        ReflectionTestUtils.setField(postulacion, "estado", EstadoPostulacion.EVALUADA);
        Evaluacion existente = Evaluacion.builder().id(100L).postulacion(postulacion).evaluador(evaluador).build();
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
        when(evaluacionRepository.findByPostulacionId(5L)).thenReturn(Optional.of(existente));
        when(detalleRepository.findByEvaluacionId(100L)).thenReturn(List.of());
        mockCriteriosCompletos();
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(evaluador));
        when(evaluacionRepository.save(any(Evaluacion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionResponse res = service.actualizar(5L, request);

        assertThat(res.getPuntajeTotal()).isEqualByComparingTo("75.00");
        verify(detalleRepository).deleteAll(List.of());
        verify(postulacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar también funciona si la postulación ya fue ACEPTADA o RECHAZADA")
    void actualizar_postulacionAceptada_permiteCorregir() {
        ReflectionTestUtils.setField(postulacion, "estado", EstadoPostulacion.ACEPTADA);
        Evaluacion existente = Evaluacion.builder().id(100L).postulacion(postulacion).evaluador(evaluador).build();
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
        when(evaluacionRepository.findByPostulacionId(5L)).thenReturn(Optional.of(existente));
        when(detalleRepository.findByEvaluacionId(100L)).thenReturn(List.of());
        mockCriteriosCompletos();
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(evaluador));
        when(evaluacionRepository.save(any(Evaluacion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionResponse res = service.actualizar(5L, request);

        assertThat(res.getPuntajeTotal()).isEqualByComparingTo("75.00");
    }

    @Test
    @DisplayName("actualizar rechaza una postulación que todavía no fue evaluada (PENDIENTE)")
    void actualizar_postulacionPendiente_lanzaExcepcion() {
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));

        assertThatThrownBy(() -> service.actualizar(5L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya evaluada, aceptada o rechazada");
        verify(evaluacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar rechaza si la postulación nunca tuvo una evaluación registrada")
    void actualizar_sinEvaluacionPrevia_lanzaExcepcion() {
        ReflectionTestUtils.setField(postulacion, "estado", EstadoPostulacion.EVALUADA);
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
        when(evaluacionRepository.findByPostulacionId(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizar(5L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("todavía no tiene una evaluación");
    }

    // --- Restricción por programas asignados a un evaluador (ver AccesoProgramaService) ---

    @org.junit.jupiter.api.AfterEach
    void limpiarContextoSeguridad() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    private void autenticarComoEvaluador(java.util.Set<Long> programasAsignados) {
        var auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                "9", null, List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_EVALUADOR")));
        auth.setDetails(programasAsignados);
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("evaluar rechaza a un evaluador restringido a otros programas")
    void evaluar_evaluadorSinAcceso_lanzaExcepcion() {
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        autenticarComoEvaluador(java.util.Set.of(99L));

        assertThatThrownBy(() -> service.evaluar(request))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(evaluacionRepository, never()).save(any());
    }
}
