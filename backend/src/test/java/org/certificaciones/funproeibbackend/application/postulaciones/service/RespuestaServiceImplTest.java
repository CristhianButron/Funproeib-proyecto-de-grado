package org.certificaciones.funproeibbackend.application.postulaciones.service;

import org.certificaciones.funproeibbackend.domain.model.enums.TipoRespuesta;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.RespuestaRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.RespuestaResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import java.util.Set;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.certificaciones.funproeibbackend.infrastructure.security.AccesoProgramaService;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.PreguntaPostulacion;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.RespuestaPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.PreguntaPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.RespuestaPostulacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RespuestaService - guardar (upsert) y listar respuestas")
class RespuestaServiceImplTest {

    @Mock private RespuestaPostulacionRepository respuestaRepository;
    @Mock private PostulacionRepository postulacionRepository;
    @Mock private PreguntaPostulacionRepository preguntaRepository;
    @Mock private PostulacionCompletitudService completitudService;

    private RespuestaServiceImpl service;

    private Postulacion postulacion;
    private PreguntaPostulacion pregunta;

    @BeforeEach
    void setUp() {
        service = new RespuestaServiceImpl(respuestaRepository, postulacionRepository, preguntaRepository, completitudService, new AccesoProgramaService());
        postulacion = Postulacion.builder().id(5L).programa(Programa.builder().id(2L).build())
                .estado(EstadoPostulacion.INCOMPLETA).build();
        pregunta = PreguntaPostulacion.builder().id(3L).programa(postulacion.getPrograma()).enunciado("¿Por qué?").build();
    }

    @Test
    @DisplayName("Guardar crea la respuesta si no existía y revisa la completitud")
    void guardar_noExistia_creaYRevisaCompletitud() {
        RespuestaRequest request = new RespuestaRequest();
        request.setIdPostulacion(5L);
        request.setIdPregunta(3L);
        request.setRespuesta("Porque sí");

        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
        when(preguntaRepository.findById(3L)).thenReturn(Optional.of(pregunta));
        when(respuestaRepository.findByPostulacionIdAndPreguntaId(5L, 3L)).thenReturn(Optional.empty());
        when(respuestaRepository.save(any(RespuestaPostulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        RespuestaResponse res = service.guardar(request);

        assertThat(res.getRespuesta()).isEqualTo("Porque sí");
        verify(completitudService).revisar(5L);
    }

    @Test
    @DisplayName("Guardar actualiza la respuesta existente en vez de duplicarla")
    void guardar_yaExistia_actualiza() {
        RespuestaPostulacion existente = RespuestaPostulacion.builder().id(10L)
                .postulacion(postulacion).pregunta(pregunta).respuesta("vieja").build();
        RespuestaRequest request = new RespuestaRequest();
        request.setIdPostulacion(5L);
        request.setIdPregunta(3L);
        request.setRespuesta("nueva");

        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
        when(preguntaRepository.findById(3L)).thenReturn(Optional.of(pregunta));
        when(respuestaRepository.findByPostulacionIdAndPreguntaId(5L, 3L)).thenReturn(Optional.of(existente));
        when(respuestaRepository.save(any(RespuestaPostulacion.class))).thenAnswer(inv -> inv.getArgument(0));

        RespuestaResponse res = service.guardar(request);

        assertThat(res.getId()).isEqualTo(10L);
        assertThat(res.getRespuesta()).isEqualTo("nueva");
    }

    @Test
    @DisplayName("Rechaza guardar si la postulación no existe")
    void guardar_postulacionInexistente_lanzaExcepcion() {
        RespuestaRequest request = new RespuestaRequest();
        request.setIdPostulacion(99L);
        when(postulacionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.guardar(request)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("listarPorPostulacion devuelve las respuestas mapeadas")
    void listarPorPostulacion_devuelveLista() {
        RespuestaPostulacion r = RespuestaPostulacion.builder().id(1L).postulacion(postulacion).pregunta(pregunta).respuesta("x").build();
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
        when(respuestaRepository.findByPostulacionId(5L)).thenReturn(java.util.List.of(r));

        assertThat(service.listarPorPostulacion(5L)).hasSize(1);
    }

    @Test
    @DisplayName("Un evaluador restringido no lee respuestas de otros programas")
    void listarPorPostulacion_evaluadorDeOtroPrograma_sinAcceso() {
        var auth = new UsernamePasswordAuthenticationToken("9", null, List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR")));
        auth.setDetails(Set.of(99L));
        SecurityContextHolder.getContext().setAuthentication(auth);
        try {
            when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
            assertThatThrownBy(() -> service.listarPorPostulacion(5L)).isInstanceOf(AccessDeniedException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    @DisplayName("Rechaza responder una pregunta de otro programa")
    void guardar_preguntaDeOtroPrograma_lanzaExcepcion() {
        RespuestaRequest request = new RespuestaRequest();
        request.setIdPostulacion(5L);
        request.setIdPregunta(4L);
        request.setRespuesta("x");
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
        when(preguntaRepository.findById(4L)).thenReturn(Optional.of(
                PreguntaPostulacion.builder().id(4L).programa(Programa.builder().id(99L).build()).build()));

        assertThatThrownBy(() -> service.guardar(request))
                .isInstanceOf(BusinessException.class).hasMessageContaining("programa");
        verify(respuestaRepository, never()).save(any());
    }

    private RespuestaRequest responder(String valor) {
        RespuestaRequest request = new RespuestaRequest();
        request.setIdPostulacion(5L);
        request.setIdPregunta(3L);
        request.setRespuesta(valor);
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
        when(preguntaRepository.findById(3L)).thenReturn(Optional.of(pregunta));
        return request;
    }

    @Test
    @DisplayName("El servidor rechaza un dato del tipo equivocado aunque la pantalla lo deje pasar")
    void guardar_tipoEquivocado_noGuarda() {
        pregunta.setTipo(TipoRespuesta.NUMERO);
        RespuestaRequest request = responder("muchos");

        assertThatThrownBy(() -> service.guardar(request)).isInstanceOf(BusinessException.class).hasMessageContaining("número");
        verify(respuestaRepository, never()).save(any());
    }

    @Test
    @DisplayName("No se responde una pregunta condicional que no corresponde")
    void guardar_condicionNoCumplida_noGuarda() {
        pregunta.setCondicion(PreguntaPostulacion.builder().id(1L).tipo(TipoRespuesta.BOOLEANO).build());
        pregunta.setValorCondicion("SI");
        RespuestaRequest request = responder("3 años");

        assertThatThrownBy(() -> service.guardar(request)).isInstanceOf(BusinessException.class).hasMessageContaining("no corresponde");
        verify(respuestaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Una respuesta que dejó de aplicar se conserva pero no se lista")
    void listar_ocultaLasQueNoAplican() {
        PreguntaPostulacion condicion = PreguntaPostulacion.builder().id(1L).tipo(TipoRespuesta.BOOLEANO).build();
        pregunta.setCondicion(condicion);
        pregunta.setValorCondicion("SI");
        when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
        when(respuestaRepository.findByPostulacionId(5L)).thenReturn(List.of(
                RespuestaPostulacion.builder().id(1L).pregunta(condicion).respuesta("NO").build(),
                RespuestaPostulacion.builder().id(2L).pregunta(pregunta).respuesta("3 años").build()));

        assertThat(service.listarPorPostulacion(5L)).extracting(RespuestaResponse::getId).containsExactly(1L);
        verify(respuestaRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Con la postulación ya evaluada no se cambian ni eliminan respuestas")
    void respuestas_postulacionEvaluada_quedanFijas() {
        postulacion.cambiarEstado(EstadoPostulacion.PENDIENTE);
        postulacion.cambiarEstado(EstadoPostulacion.EVALUADA);
        RespuestaRequest request = responder("otra");
        when(respuestaRepository.findById(8L)).thenReturn(Optional.of(RespuestaPostulacion.builder().id(8L).postulacion(postulacion).build()));

        assertThatThrownBy(() -> service.guardar(request)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.eliminar(8L)).isInstanceOf(BusinessException.class);
        verify(respuestaRepository, never()).save(any());
        verify(respuestaRepository, never()).delete(any());
    }
}
