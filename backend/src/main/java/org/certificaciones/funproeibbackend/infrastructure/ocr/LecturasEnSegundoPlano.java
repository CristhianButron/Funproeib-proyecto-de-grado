package org.certificaciones.funproeibbackend.infrastructure.ocr;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.port.LectorCarnet;
import org.certificaciones.funproeibbackend.application.port.SolicitudLecturaCarnet;
import org.certificaciones.funproeibbackend.application.usuarios.service.ColaLecturasCarnet;
import org.certificaciones.funproeibbackend.application.usuarios.service.DespachoLecturasCarnet;
import org.certificaciones.funproeibbackend.infrastructure.transaction.TransaccionActual;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Quien se registra no espera la lectura: se guarda el pedido y se atiende al confirmarse el registro.
@Component
@RequiredArgsConstructor
public class LecturasEnSegundoPlano implements SolicitudLecturaCarnet {

    private static final Logger log = LoggerFactory.getLogger(LecturasEnSegundoPlano.class);

    private final ColaLecturasCarnet cola;
    private final DespachoLecturasCarnet despacho;
    private final LectorCarnet lector;
    // Un hilo propio: una lectura tarda segundos y no debe frenar los correos ni las tareas programadas.
    private final ExecutorService hilo = Executors.newSingleThreadExecutor(tarea -> {
        Thread t = new Thread(tarea, "lectura-carnet");
        t.setDaemon(true);
        return t;
    });

    @Override
    public void solicitar(Long idUsuario) {
        if (!lector.habilitado()) {
            return;
        }
        cola.encolar(idUsuario);
        TransaccionActual.alConfirmar("leer el carnet de la cuenta " + idUsuario, this::atender);
    }

    // Recoge los reintentos y lo que quedó a medias si el servidor se detuvo.
    @Scheduled(fixedDelayString = "${app.ocr.revision-ms:60000}", initialDelayString = "${app.ocr.revision-ms:60000}")
    public void atender() {
        if (lector.habilitado()) {
            hilo.execute(() -> {
                try {
                    despacho.leerPendientes();
                } catch (RuntimeException e) {
                    log.error("Falló la revisión de carnets por leer", e);
                }
            });
        }
    }

    @PreDestroy
    void detener() {
        hilo.shutdownNow();
    }
}
