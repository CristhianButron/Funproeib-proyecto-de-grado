package org.certificaciones.funproeibbackend.infrastructure.security;

import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToLongFunction;

// Decide si el usuario autenticado puede tocar un programa (ver Usuario.programasAsignados); vacío = sin restricción, ADMIN nunca se restringe.
@Component("accesoPrograma")
public class AccesoProgramaService implements AccesoPrograma {

    public boolean permitido(Long idPrograma, Authentication authentication) {
        if (authentication == null || idPrograma == null) {
            return true;
        }
        if (esAdmin(authentication)) {
            return true;
        }
        Set<Long> asignados = programasAsignados(authentication);
        return asignados.isEmpty() || asignados.contains(idPrograma);
    }

    public boolean esEvaluadorRestringido(Authentication authentication) {
        if (authentication == null || esAdmin(authentication)) {
            return false;
        }
        return !programasAsignados(authentication).isEmpty();
    }

    @SuppressWarnings("unchecked")
    public Set<Long> programasAsignados(Authentication authentication) {
        if (authentication == null) {
            return Set.of();
        }
        Object details = authentication.getDetails();
        return details instanceof Set<?> s ? (Set<Long>) s : Set.of();
    }

    private boolean esAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    // --- Helpers que leen el SecurityContext directamente, para usar dentro de un service ---

    @Override
    public void verificarAcceso(Long idPrograma) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!permitido(idPrograma, authentication)) {
            throw new AccessDeniedException("No tienes acceso a este programa");
        }
    }

    @Override
    public void verificarAccesoAAlguno(List<Long> idsProgramas) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (esEvaluadorRestringido(authentication)
                && idsProgramas.stream().noneMatch(programasAsignados(authentication)::contains)) {
            throw new AccessDeniedException("No tienes acceso a los programas de este postulante");
        }
    }

    @Override
    public Optional<Set<Long>> programasPermitidos() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return esEvaluadorRestringido(authentication) ? Optional.of(programasAsignados(authentication)) : Optional.empty();
    }

    @Override
    public <T> List<T> filtrarPorAsignacion(List<T> items, ToLongFunction<T> idPrograma) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!esEvaluadorRestringido(authentication)) {
            return items;
        }
        Set<Long> asignados = programasAsignados(authentication);
        return items.stream().filter(item -> asignados.contains(idPrograma.applyAsLong(item))).toList();
    }
}
