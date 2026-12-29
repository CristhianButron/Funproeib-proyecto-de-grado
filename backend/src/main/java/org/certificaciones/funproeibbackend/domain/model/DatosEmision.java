package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;

import java.time.LocalDate;

/** Quién emitió el documento y cuándo. Ambos son opcionales: no todo documento los tiene. */
public record DatosEmision(String emisor, LocalDate fechaEmision) {

    public static final int EMISOR_MAXIMO = 150;

    public static DatosEmision de(String emisor, LocalDate fechaEmision, LocalDate hoy) {
        String limpio = emisor == null || emisor.isBlank() ? null : emisor.strip();
        if (limpio != null && limpio.length() > EMISOR_MAXIMO) {
            throw new BusinessException("El emisor no puede superar los " + EMISOR_MAXIMO + " caracteres");
        }
        if (fechaEmision != null && fechaEmision.isAfter(hoy)) {
            throw new BusinessException("La fecha de emisión no puede ser futura");
        }
        return new DatosEmision(limpio, fechaEmision);
    }
}
