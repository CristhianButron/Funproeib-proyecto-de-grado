package org.certificaciones.funproeibbackend.application.port;

import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import java.util.Set;

public interface GeneradorToken {

    String generarToken(Long idUsuario, RolUsuario rol, Set<Permiso> permisos, Set<Long> programasAsignados);
}
