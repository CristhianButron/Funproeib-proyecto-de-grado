package org.certificaciones.funproeibbackend.application.programas.service;

import org.certificaciones.funproeibbackend.application.programas.dto.ProgramaRequest;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPrograma;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoPrograma;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.infrastructure.security.AccesoProgramaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProgramaService - cierre automático por fechaFin")
class ProgramaServiceImplTest {

    @Mock private ProgramaRepository programaRepository;
    @Mock private PostulacionRepository postulacionRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) private AccesoProgramaService accesoPrograma;

    @InjectMocks private ProgramaServiceImpl service;

    private Programa vencidoActivo;
    private Programa vencidoAbierto;

    @BeforeEach
    void setUp() {
        vencidoActivo = Programa.builder()
                .id(1L).nombre("Diplomado A").tipo(TipoPrograma.DIPLOMADO)
                .fechaInicio(LocalDate.now().minusMonths(2))
                .fechaFin(LocalDate.now().minusDays(1))
                .cuposDisponibles(20)
                .estado(EstadoPrograma.ACTIVO)
                .build();

        vencidoAbierto = Programa.builder()
                .id(2L).nombre("Taller B").tipo(TipoPrograma.TALLER)
                .fechaInicio(LocalDate.now().minusMonths(1))
                .fechaFin(LocalDate.now().minusDays(3))
                .cuposDisponibles(15)
                .estado(EstadoPrograma.ABIERTO)
                .build();
    }

    @Test
    @DisplayName("cierra todos los programas cuya fechaFin ya pasó y no estaban CERRADO")
    void cerrarProgramasFinalizados_marcaComoCerradoLosVencidos() {
        when(programaRepository.findByFechaFinBeforeAndEstadoNot(any(LocalDate.class), eq(EstadoPrograma.CERRADO)))
                .thenReturn(List.of(vencidoActivo, vencidoAbierto));

        int cerrados = service.cerrarProgramasFinalizados();

        assertThat(cerrados).isEqualTo(2);
        assertThat(vencidoActivo.getEstado()).isEqualTo(EstadoPrograma.CERRADO);
        assertThat(vencidoAbierto.getEstado()).isEqualTo(EstadoPrograma.CERRADO);

        ArgumentCaptor<List<Programa>> captor = ArgumentCaptor.forClass(List.class);
        verify(programaRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).containsExactlyInAnyOrder(vencidoActivo, vencidoAbierto);
    }

    @Test
    @DisplayName("no hace nada cuando no hay programas vencidos")
    void cerrarProgramasFinalizados_sinVencidos_noModificaNada() {
        when(programaRepository.findByFechaFinBeforeAndEstadoNot(any(LocalDate.class), eq(EstadoPrograma.CERRADO)))
                .thenReturn(List.of());

        int cerrados = service.cerrarProgramasFinalizados();

        assertThat(cerrados).isZero();
        verify(programaRepository).saveAll(List.of());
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
    @DisplayName("listarTodos recorta la lista a los programas asignados de un evaluador restringido")
    void listarTodos_evaluadorRestringido_filtraPorProgramasAsignados() {
        when(programaRepository.findAll()).thenReturn(List.of(vencidoActivo, vencidoAbierto));
        when(postulacionRepository.contarPorPrograma(any())).thenReturn(List.of());
        when(postulacionRepository.contarPorProgramaYEstado(any(), any())).thenReturn(List.of());
        autenticarComoEvaluador(Set.of(1L));

        assertThat(service.listarTodos()).extracting(r -> r.getId()).containsExactly(1L);
    }

    @Test
    @DisplayName("listarTodos no recorta nada para un evaluador sin restricción (conjunto vacío)")
    void listarTodos_evaluadorSinRestriccion_noFiltra() {
        when(programaRepository.findAll()).thenReturn(List.of(vencidoActivo, vencidoAbierto));
        when(postulacionRepository.contarPorPrograma(any())).thenReturn(List.of());
        when(postulacionRepository.contarPorProgramaYEstado(any(), any())).thenReturn(List.of());
        autenticarComoEvaluador(Set.of());

        assertThat(service.listarTodos()).hasSize(2);
    }

    @Test
    @DisplayName("actualizar rechaza a un evaluador restringido a otros programas")
    void actualizar_evaluadorSinAcceso_lanzaExcepcion() {
        when(programaRepository.findById(1L)).thenReturn(java.util.Optional.of(vencidoActivo));
        autenticarComoEvaluador(Set.of(2L));

        org.certificaciones.funproeibbackend.application.programas.dto.ProgramaRequest request = new org.certificaciones.funproeibbackend.application.programas.dto.ProgramaRequest();
        request.setFechaInicio(LocalDate.now());
        request.setFechaFin(LocalDate.now().plusMonths(1));

        assertThatThrownBy(() -> service.actualizar(1L, request))
                .isInstanceOf(AccessDeniedException.class);
        verify(programaRepository, never()).save(any());
    }
}
