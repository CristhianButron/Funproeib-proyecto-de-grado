package org.certificaciones.funproeibbackend.application.postulaciones.service;

import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPrograma;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Recordatorio de postulaciones incompletas")
class RecordatorioPostulacionServiceTest {

    @Mock private PostulacionRepository postulacionRepository;
    @Mock private PostulacionCompletitudService completitudService;
    @Mock private EmailService emailService;
    @InjectMocks private RecordatorioPostulacionService service;

    private Postulacion incompleta(int diasParaIniciar, EstadoPrograma estado, boolean activo) {
        Postulacion p = Postulacion.builder().id(4L).estado(EstadoPostulacion.INCOMPLETA)
                .programa(Programa.builder().nombre("Curso").estado(estado).fechaInicio(LocalDate.now().plusDays(diasParaIniciar)).build())
                .usuario(Usuario.builder().nombre("Ana").correo("ana@correo.com").activo(activo).emailVerificado(true).build()).build();
        when(postulacionRepository.findByEstado(EstadoPostulacion.INCOMPLETA)).thenReturn(List.of(p));
        return p;
    }

    @ParameterizedTest(name = "a {0} días usa el aviso de {1}")
    @CsvSource({"7, 7", "3, 7", "2, 2", "1, 2"})
    void avisaUnaVezPorTramo(int dias, int aviso) {
        Postulacion p = incompleta(dias, EstadoPrograma.ABIERTO, true);
        when(completitudService.faltantes(p)).thenReturn(List.of("Título"));
        LocalDate inicio = LocalDate.now().plusDays(dias);

        service.enviarRecordatorios();

        verify(emailService).enviarRecordatorioPostulacion("ana@correo.com", "Ana", "Curso", inicio, List.of("Título"),
                "recordatorio:4:" + inicio + ":" + aviso);
    }

    @ParameterizedTest(name = "{0} días, programa {1}, cuenta activa {2}")
    @CsvSource({"8, ABIERTO, true", "0, ABIERTO, true", "-3, ABIERTO, true", "5, CERRADO, true", "5, ABIERTO, false"})
    void noMolestaSinMotivo(int dias, EstadoPrograma estado, boolean activo) {
        incompleta(dias, estado, activo);
        service.enviarRecordatorios();
        verifyNoInteractions(emailService);
    }
}
