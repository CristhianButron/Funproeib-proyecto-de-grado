package org.certificaciones.funproeibbackend.application.port;

import java.util.Optional;

// Quién hace la petición en curso, según su sesión; nunca según un id enviado en el cuerpo de la petición.
public interface UsuarioActual {

    /** Vacío en procesos automáticos o peticiones sin sesión. */
    Optional<Long> id();
}
