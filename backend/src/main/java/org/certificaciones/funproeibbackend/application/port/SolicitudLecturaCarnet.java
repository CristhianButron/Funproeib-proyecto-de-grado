package org.certificaciones.funproeibbackend.application.port;

public interface SolicitudLecturaCarnet {

    /** Pide leer el carnet de la cuenta en segundo plano cuando se confirme la operación en curso. No hace nada si la lectura está desactivada. */
    void solicitar(Long idUsuario);
}
