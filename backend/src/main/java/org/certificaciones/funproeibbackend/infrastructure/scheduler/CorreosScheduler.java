package org.certificaciones.funproeibbackend.infrastructure.scheduler;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.correos.service.DespachoCorreos;
import org.certificaciones.funproeibbackend.application.postulaciones.service.RecordatorioPostulacionService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CorreosScheduler {

    private final DespachoCorreos despacho;
    private final RecordatorioPostulacionService recordatorios;

    @Scheduled(fixedDelayString = "${app.mail.revision-ms:60000}", initialDelayString = "${app.mail.revision-ms:60000}")
    public void enviarPendientes() {
        despacho.despacharPendientes();
    }

    @Scheduled(cron = "${app.mail.recordatorios-cron:0 0 8 * * *}")
    public void recordarPostulacionesIncompletas() {
        recordatorios.enviarRecordatorios();
    }
}
