package org.certificaciones.funproeibbackend.application.programas.service;

import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.application.programas.dto.ReqDocumentoRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.ReqDocumentoResponse;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.ReqDocumento;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReqDocumentoService - requisitos documentales de un programa")
class ReqDocumentoServiceImplTest {

    @Mock private ReqDocumentoRepository reqDocumentoRepository;
    @Mock private ProgramaRepository programaRepository;
    @Mock private DocumentoRepository documentoRepository;
    @Mock private PostulacionCompletitudService completitudService;
    @Mock(answer = Answers.CALLS_REAL_METHODS) private AccesoProgramaService accesoPrograma;

    private ReqDocumentoServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ReqDocumentoServiceImpl(reqDocumentoRepository, programaRepository, documentoRepository, accesoPrograma, completitudService);
    }

    @Test
    @DisplayName("Crear devuelve el requisito con el nombre del programa")
    void crear_devuelveConNombrePrograma() {
        Programa programa = Programa.builder().id(2L).nombre("Diplomado EIB").build();
        ReqDocumentoRequest request = new ReqDocumentoRequest();
        request.setIdPrograma(2L);
        request.setNombreDocumento("CI");
        request.setTipoPermitido(TipoDocumento.PDF);

        when(programaRepository.findById(2L)).thenReturn(Optional.of(programa));
        when(reqDocumentoRepository.save(any(ReqDocumento.class))).thenAnswer(inv -> inv.getArgument(0));

        ReqDocumentoResponse res = service.crear(request);

        assertThat(res.getNombrePrograma()).isEqualTo("Diplomado EIB");
        assertThat(res.getNombreDocumento()).isEqualTo("CI");
    }

    @Test
    @DisplayName("Rechaza crear si el programa no existe")
    void crear_programaInexistente_lanzaExcepcion() {
        ReqDocumentoRequest request = new ReqDocumentoRequest();
        request.setIdPrograma(99L);
        when(programaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.crear(request)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("listarPorPrograma devuelve los requisitos del programa")
    void listarPorPrograma_devuelveLista() {
        Programa programa = Programa.builder().id(2L).nombre("Diplomado EIB").build();
        ReqDocumento r = ReqDocumento.builder().id(1L).programa(programa).nombreDocumento("CI").tipoPermitido(TipoDocumento.PDF).build();
        when(reqDocumentoRepository.findByProgramaId(2L)).thenReturn(List.of(r));

        assertThat(service.listarPorPrograma(2L)).hasSize(1);
    }

    @Test
    @DisplayName("actualizar corrige los datos de un requisito existente")
    void actualizar_corrigeLosDatos() {
        Programa programa = Programa.builder().id(2L).nombre("Diplomado EIB").build();
        ReqDocumento existente = ReqDocumento.builder().id(1L).programa(programa)
                .nombreDocumento("CI").tipoPermitido(TipoDocumento.PDF).obligatorio(true).build();
        when(reqDocumentoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(reqDocumentoRepository.save(any(ReqDocumento.class))).thenAnswer(inv -> inv.getArgument(0));

        ReqDocumentoRequest request = new ReqDocumentoRequest();
        request.setIdPrograma(2L);
        request.setNombreDocumento("Cédula de identidad");
        request.setTipoPermitido(TipoDocumento.PNG);
        request.setObligatorio(false);

        ReqDocumentoResponse res = service.actualizar(1L, request);

        assertThat(res.getNombreDocumento()).isEqualTo("Cédula de identidad");
        assertThat(res.getTipoPermitido()).isEqualTo(TipoDocumento.PNG);
        assertThat(res.getObligatorio()).isFalse();
    }

    @Test
    @DisplayName("eliminar borra un requisito que todavía no tiene documentos subidos")
    void eliminar_sinDocumentos_borra() {
        Programa programa = Programa.builder().id(2L).build();
        ReqDocumento existente = ReqDocumento.builder().id(1L).programa(programa).nombreDocumento("CI").tipoPermitido(TipoDocumento.PDF).build();
        when(reqDocumentoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(documentoRepository.existsByReqDocumentoId(1L)).thenReturn(false);

        service.eliminar(1L);

        verify(reqDocumentoRepository).delete(existente);
    }

    @Test
    @DisplayName("eliminar rechaza borrar un requisito que ya tiene documentos subidos")
    void eliminar_conDocumentos_lanzaExcepcion() {
        Programa programa = Programa.builder().id(2L).build();
        ReqDocumento existente = ReqDocumento.builder().id(1L).programa(programa).nombreDocumento("CI").tipoPermitido(TipoDocumento.PDF).build();
        when(reqDocumentoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(documentoRepository.existsByReqDocumentoId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.eliminar(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("No se puede eliminar");
        verify(reqDocumentoRepository, never()).delete(any());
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
        ReqDocumentoRequest request = new ReqDocumentoRequest();
        request.setIdPrograma(2L);
        request.setNombreDocumento("CI");
        request.setTipoPermitido(TipoDocumento.PDF);
        autenticarComoEvaluador(java.util.Set.of(5L));

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(reqDocumentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar rechaza a un evaluador restringido a otros programas")
    void actualizar_evaluadorSinAcceso_lanzaExcepcion() {
        Programa programa = Programa.builder().id(2L).build();
        ReqDocumento existente = ReqDocumento.builder().id(1L).programa(programa)
                .nombreDocumento("CI").tipoPermitido(TipoDocumento.PDF).build();
        when(reqDocumentoRepository.findById(1L)).thenReturn(Optional.of(existente));
        autenticarComoEvaluador(java.util.Set.of(5L));

        ReqDocumentoRequest request = new ReqDocumentoRequest();
        request.setIdPrograma(2L);
        request.setNombreDocumento("Otro nombre");
        request.setTipoPermitido(TipoDocumento.PDF);

        assertThatThrownBy(() -> service.actualizar(1L, request))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(reqDocumentoRepository, never()).save(any());
    }
}
