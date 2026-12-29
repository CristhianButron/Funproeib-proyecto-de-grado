package org.certificaciones.funproeibbackend.application.programas.service;

import org.certificaciones.funproeibbackend.domain.model.enums.TipoRespuesta;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.repository.RespuestaPostulacionRepository;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.application.programas.dto.PreguntaRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.PreguntaResponse;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.PreguntaPostulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.repository.PreguntaPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.infrastructure.security.AccesoProgramaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PreguntaService - crear, listar y eliminar preguntas de postulación")
class PreguntaServiceImplTest {

    @Mock private PreguntaPostulacionRepository preguntaRepository;
    @Mock private RespuestaPostulacionRepository respuestaRepository;
    @Mock private ProgramaRepository programaRepository;
    @Mock private PostulacionCompletitudService completitudService;
    @Mock(answer = Answers.CALLS_REAL_METHODS) private AccesoProgramaService accesoPrograma;

    private PreguntaServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PreguntaServiceImpl(preguntaRepository, respuestaRepository, programaRepository, accesoPrograma, completitudService);
    }

    @Test
    @DisplayName("Crear asigna el orden indicado y queda ligada al programa")
    void crear_conOrden_creaPregunta() {
        Programa programa = Programa.builder().id(2L).nombre("Diplomado").build();
        PreguntaRequest request = new PreguntaRequest();
        request.setIdPrograma(2L);
        request.setEnunciado("¿Por qué te interesa?");
        request.setOrden(3);

        when(programaRepository.findById(2L)).thenReturn(Optional.of(programa));
        when(preguntaRepository.save(any(PreguntaPostulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        PreguntaResponse res = service.crear(request);

        assertThat(res.getOrden()).isEqualTo(3);
        assertThat(res.getIdPrograma()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Crear sin orden especificado usa 1 por defecto")
    void crear_sinOrden_usaUnoPorDefecto() {
        Programa programa = Programa.builder().id(2L).build();
        PreguntaRequest request = new PreguntaRequest();
        request.setIdPrograma(2L);
        request.setEnunciado("¿Por qué te interesa?");
        request.setOrden(null);

        when(programaRepository.findById(2L)).thenReturn(Optional.of(programa));
        when(preguntaRepository.save(any(PreguntaPostulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        PreguntaResponse res = service.crear(request);

        assertThat(res.getOrden()).isEqualTo(1);
    }

    @Test
    @DisplayName("Rechaza crear si el programa no existe")
    void crear_programaInexistente_lanzaExcepcion() {
        PreguntaRequest request = new PreguntaRequest();
        request.setIdPrograma(99L);
        when(programaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.crear(request)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("listarPorPrograma devuelve las preguntas ordenadas")
    void listarPorPrograma_devuelveLista() {
        Programa programa = Programa.builder().id(2L).build();
        PreguntaPostulacion p = PreguntaPostulacion.builder().id(1L).programa(programa).enunciado("x").orden(1).build();
        when(preguntaRepository.findByProgramaIdOrderByOrdenAsc(2L)).thenReturn(List.of(p));

        assertThat(service.listarPorPrograma(2L)).hasSize(1);
    }

    @Test
    @DisplayName("Eliminar borra la pregunta si existe")
    void eliminar_existente_borra() {
        Programa programa = Programa.builder().id(2L).build();
        PreguntaPostulacion pregunta = PreguntaPostulacion.builder().id(1L).programa(programa).build();
        when(preguntaRepository.findById(1L)).thenReturn(Optional.of(pregunta));

        service.eliminar(1L);

        verify(preguntaRepository).delete(pregunta);
    }

    @Test
    @DisplayName("Rechaza eliminar una pregunta que no existe")
    void eliminar_inexistente_lanzaExcepcion() {
        when(preguntaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.eliminar(1L)).isInstanceOf(ResourceNotFoundException.class);
        verify(preguntaRepository, never()).delete(any());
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
    @DisplayName("crear rechaza a un evaluador restringido a otros programas")
    void crear_evaluadorSinAcceso_lanzaExcepcion() {
        PreguntaRequest request = new PreguntaRequest();
        request.setIdPrograma(2L);
        request.setEnunciado("¿Por qué te interesa?");
        autenticarComoEvaluador(java.util.Set.of(5L));

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(preguntaRepository, never()).save(any());
    }

    @Test
    @DisplayName("eliminar rechaza a un evaluador restringido a otros programas")
    void eliminar_evaluadorSinAcceso_lanzaExcepcion() {
        Programa programa = Programa.builder().id(2L).build();
        PreguntaPostulacion pregunta = PreguntaPostulacion.builder().id(1L).programa(programa).build();
        when(preguntaRepository.findById(1L)).thenReturn(Optional.of(pregunta));
        autenticarComoEvaluador(java.util.Set.of(5L));

        assertThatThrownBy(() -> service.eliminar(1L))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(preguntaRepository, never()).delete(any());
    }

    // --- Tipos de respuesta ---

    @Test
    @DisplayName("Crear guarda tipo, opciones y condición")
    void crear_seleccionCondicional() {
        Programa programa = Programa.builder().id(2L).build();
        PreguntaPostulacion condicion = PreguntaPostulacion.builder().id(1L).programa(programa).tipo(TipoRespuesta.BOOLEANO).build();
        when(programaRepository.findById(2L)).thenReturn(Optional.of(programa));
        when(preguntaRepository.findById(1L)).thenReturn(Optional.of(condicion));
        when(preguntaRepository.save(any(PreguntaPostulacion.class))).thenAnswer(inv -> inv.getArgument(0));
        PreguntaRequest request = new PreguntaRequest();
        request.setIdPrograma(2L);
        request.setEnunciado("¿En qué área?");
        request.setTipo(TipoRespuesta.SELECCION_UNICA);
        request.setObligatoria(false);
        request.setOpciones(List.of(" Educación ", "Salud"));
        request.setIdPreguntaCondicion(1L);
        request.setValorCondicion("SI");

        PreguntaResponse res = service.crear(request);

        assertThat(res.getOpciones()).containsExactly("Educación", "Salud");
        assertThat(res.getObligatoria()).isFalse();
        assertThat(res.getIdPreguntaCondicion()).isEqualTo(1L);
        assertThat(res.getValorCondicion()).isEqualTo("SI");
    }

    @Test
    @DisplayName("Una pregunta respondida o de la que depende otra no se elimina")
    void eliminar_enUso_lanzaExcepcion() {
        PreguntaPostulacion pregunta = PreguntaPostulacion.builder().id(1L).programa(Programa.builder().id(2L).build()).build();
        when(preguntaRepository.findById(1L)).thenReturn(Optional.of(pregunta));

        when(respuestaRepository.existsByPreguntaId(1L)).thenReturn(true);
        assertThatThrownBy(() -> service.eliminar(1L)).isInstanceOf(BusinessException.class).hasMessageContaining("respondieron");

        when(respuestaRepository.existsByPreguntaId(1L)).thenReturn(false);
        when(preguntaRepository.existsByCondicionId(1L)).thenReturn(true);
        assertThatThrownBy(() -> service.eliminar(1L)).isInstanceOf(BusinessException.class).hasMessageContaining("depende");
        verify(preguntaRepository, never()).delete(any());
    }
}
