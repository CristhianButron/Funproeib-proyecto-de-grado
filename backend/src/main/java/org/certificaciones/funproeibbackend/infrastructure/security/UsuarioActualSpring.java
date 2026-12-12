package org.certificaciones.funproeibbackend.infrastructure.security;

import org.certificaciones.funproeibbackend.application.port.UsuarioActual;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

// El nombre de la autenticación es el id del usuario (ver JwtAuthenticationFilter).
@Component
public class UsuarioActualSpring implements UsuarioActual {

    @Override
    public Optional<Long> id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return Optional.of(Long.valueOf(authentication.getName()));
    }
}
