package org.certificaciones.funproeibbackend.application.postulaciones.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPrograma;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

// Recuerda a quien dejó su postulación incompleta que el programa está por iniciar: un aviso a 7 días y otro a 2.
@Service
@RequiredArgsConstructor
public class RecordatorioPostulacionService {

    private static final int PRIMER_AVISO = 7;
    private static final int ULTIMO_AVISO = 2;

    private final PostulacionRepository postulacionRepository;
    private final PostulacionCompletitudService completitudService;
    private final EmailService emailService;

    @Transactional
    public void enviarRecordatorios() {
        LocalDate hoy = LocalDate.now();
        postulacionRepository.findByEstado(EstadoPostulacion.INCOMPLETA).forEach(p -> recordar(p, hoy));
    }

    private void recordar(Postulacion postulacion, LocalDate hoy) {
        Programa programa = postulacion.getPrograma();
        Usuario usuario = postulacion.getUsuario();
        long dias = ChronoUnit.DAYS.between(hoy, programa.getFechaInicio());
        if (programa.getEstado() != EstadoPrograma.ABIERTO || dias < 1 || dias > PRIMER_AVISO
                || !Boolean.TRUE.equals(usuario.getActivo()) || !Boolean.TRUE.equals(usuario.getEmailVerificado())) {
            return;
        }
        // Por tramo y no por día exacto: si el sistema estuvo apagado ese día, avisa al siguiente. La clave evita repetirlo.
        int aviso = dias <= ULTIMO_AVISO ? ULTIMO_AVISO : PRIMER_AVISO;
        String clave = "recordatorio:" + postulacion.getId() + ":" + programa.getFechaInicio() + ":" + aviso;
        emailService.enviarRecordatorioPostulacion(usuario.getCorreo(), usuario.getNombre(), programa.getNombre(),
                programa.getFechaInicio(), completitudService.faltantes(postulacion), clave);
    }
}
