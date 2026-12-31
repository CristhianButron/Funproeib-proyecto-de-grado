package org.certificaciones.funproeibbackend.infrastructure.security;

import org.certificaciones.funproeibbackend.application.port.PermisosActuales;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

// Las autoridades las pone JwtAuthenticationFilter: ROLE_<rol> y PERM_<permiso>.
@Component
public class PermisosActualesSpring implements PermisosActuales {

    @Override
    public boolean esAdmin() {
        return tieneAutoridad("ROLE_ADMIN");
    }

    @Override
    public boolean tiene(Permiso permiso) {
        return esAdmin() || tieneAutoridad("PERM_" + permiso.name());
    }

    private static boolean tieneAutoridad(String autoridad) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream().anyMatch(a -> autoridad.equals(a.getAuthority()));
    }
}
