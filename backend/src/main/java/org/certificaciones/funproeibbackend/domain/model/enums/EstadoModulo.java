package org.certificaciones.funproeibbackend.domain.model.enums;

// SIN_INFORMACION no es un resultado: significa que nadie registró nada todavía, nunca que reprobó.
public enum EstadoModulo {
    SIN_INFORMACION, EN_CURSO, APROBADO, REPROBADO;

    public boolean esResultado() {
        return this == APROBADO || this == REPROBADO;
    }
}
