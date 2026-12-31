package org.certificaciones.funproeibbackend.domain.model.enums;

public enum ResultadoCampo {
    COINCIDE,
    NO_COINCIDE,
    NO_LEGIBLE,
    // El número es igual, pero el complemento (el "1B" de 4822012-1B) aparece solo en el registro o solo en el carnet.
    REVISAR_COMPLEMENTO
}
