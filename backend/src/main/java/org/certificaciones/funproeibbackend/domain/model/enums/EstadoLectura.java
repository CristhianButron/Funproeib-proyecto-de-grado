package org.certificaciones.funproeibbackend.domain.model.enums;

public enum EstadoLectura {
    PENDIENTE,
    LISTA,
    // Se agotaron los intentos: el carnet se revisa a mano, como siempre.
    FALLIDA
}
