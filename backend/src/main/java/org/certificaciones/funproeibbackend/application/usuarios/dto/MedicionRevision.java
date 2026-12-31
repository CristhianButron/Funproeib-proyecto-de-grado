package org.certificaciones.funproeibbackend.application.usuarios.dto;

/** Lo que midió la pantalla de revisión; segundos null = no se midió. */
public record MedicionRevision(Integer segundos, boolean conOcr) {

    // Más de una hora es una pestaña olvidada, no una revisión.
    private static final int MAXIMO_SEGUNDOS = 3600;

    public boolean esValida() {
        return segundos != null && segundos > 0 && segundos <= MAXIMO_SEGUNDOS;
    }
}
