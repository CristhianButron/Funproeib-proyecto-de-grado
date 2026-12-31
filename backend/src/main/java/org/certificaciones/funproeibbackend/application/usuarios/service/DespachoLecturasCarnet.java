package org.certificaciones.funproeibbackend.application.usuarios.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.port.AlmacenamientoArchivos;
import org.certificaciones.funproeibbackend.application.port.LectorCarnet;
import org.certificaciones.funproeibbackend.domain.model.DatosCarnet;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

// Lee los carnets pendientes. Sin transacción propia: no se retiene una conexión a la base mientras dura la lectura.
@Service
@RequiredArgsConstructor
public class DespachoLecturasCarnet {

    private static final Logger log = LoggerFactory.getLogger(DespachoLecturasCarnet.class);

    private final ColaLecturasCarnet cola;
    private final LectorCarnet lector;
    private final AlmacenamientoArchivos almacenamiento;

    public void leerPendientes() {
        if (!lector.habilitado()) {
            return;
        }
        for (Long idUsuario : cola.porLeer()) {
            // Con el servicio caído no tiene sentido esperar el tiempo máximo de cada una: seguirán en la próxima pasada.
            if (!leer(idUsuario)) {
                return;
            }
        }
    }

    /** Falso solo si se intentó leer y falló. */
    private boolean leer(Long idUsuario) {
        return cola.reclamar(idUsuario).map(usuario -> {
            DatosCarnet datos;
            try {
                datos = lector.leer(foto(usuario.getRutaCarnetAnverso()), foto(usuario.getRutaCarnetReverso()));
            } catch (RuntimeException e) {
                log.warn("No se pudo leer el carnet de la cuenta {}: {}", idUsuario, e.getMessage());
                cola.fallar(idUsuario);
                return false;
            }
            cola.registrar(idUsuario, datos);
            return true;
        }).orElse(true);
    }

    private byte[] foto(String ruta) {
        String error = "No se pudo leer la foto del carnet";
        return almacenamiento.obtener(ruta, "carnet", error, error).getContenido();
    }
}
