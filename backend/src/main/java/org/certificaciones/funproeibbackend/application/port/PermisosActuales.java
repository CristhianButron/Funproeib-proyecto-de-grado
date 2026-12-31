package org.certificaciones.funproeibbackend.application.port;

import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;

// Qué puede hacer quien hace la petición en curso, según su sesión.
public interface PermisosActuales {

    boolean esAdmin();

    /** Un administrador tiene todos. */
    boolean tiene(Permiso permiso);
}
