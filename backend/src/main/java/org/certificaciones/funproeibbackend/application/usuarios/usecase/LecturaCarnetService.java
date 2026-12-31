package org.certificaciones.funproeibbackend.application.usuarios.usecase;

import org.certificaciones.funproeibbackend.application.usuarios.dto.LecturaCarnetResponse;

public interface LecturaCarnetService {

    LecturaCarnetResponse obtener(Long idUsuario);

    /** Para cuentas anteriores a la lectura automática o cuando falló. */
    LecturaCarnetResponse volverALeer(Long idUsuario);
}
