package org.certificaciones.funproeibbackend.application.correos.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.port.ServidorCorreo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

// Envía lo guardado en la bandeja. Sin transacción propia: no se retiene una conexión a la base mientras responde el SMTP.
@Service
@RequiredArgsConstructor
public class DespachoCorreos {

    private static final Logger log = LoggerFactory.getLogger(DespachoCorreos.class);
    private static final int POR_PASADA = 50;
    // Con el servicio caído no tiene sentido esperar el tiempo máximo de cada uno: seguirán en la próxima pasada.
    private static final int FALLOS_SEGUIDOS = 3;

    private final BandejaCorreos bandeja;
    private final ServidorCorreo servidorCorreo;

    public void despacharPendientes() {
        if (!servidorCorreo.habilitado()) {
            return;
        }
        int fallos = 0;
        for (Long id : bandeja.prepararPasada(POR_PASADA)) {
            fallos = despachar(id) ? 0 : fallos + 1;
            if (fallos == FALLOS_SEGUIDOS) {
                return;
            }
        }
    }

    /** Falso solo si se intentó enviar y falló. */
    public boolean despachar(Long id) {
        return bandeja.reclamar(id).map(correo -> {
            try {
                servidorCorreo.enviar(correo.getDestinatario(), correo.getAsunto(), correo.getCuerpo());
            } catch (RuntimeException e) {
                log.warn("Falló el intento {} de enviar el correo {}: {}", correo.getIntentos(), id, e.getMessage());
                bandeja.fallar(id, e.getMessage());
                return false;
            }
            // Fuera del try: si falla al anotarlo, el correo ya salió y no debe reintentarse.
            bandeja.confirmar(id);
            log.info("Correo {} ({}) enviado", id, correo.getTipo());
            return true;
        }).orElse(true);
    }
}
