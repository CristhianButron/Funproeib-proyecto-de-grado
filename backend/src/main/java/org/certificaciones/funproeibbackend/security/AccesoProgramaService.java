package org.certificaciones.funproeibbackend.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.function.ToLongFunction;

/**
 * Decide si el usuario autenticado puede tocar UN programa en concreto, a
 * partir de los ids que JwtAuthenticationFilter dejó en
 * authentication.getDetails() (ver Usuario.programasAsignados). Un
 * conjunto vacío significa "sin restricción" (ve todos los programas,
 * el comportamiento de siempre); ADMIN nunca se restringe.
 *
 * Sin autenticación en el contexto (llamadas internas, jobs programados,
 * pruebas unitarias que no armaron un SecurityContext) tampoco se
 * restringe: esto no es una autorización de ruta -esa ya pasó por
 * SecurityConfig/@PreAuthorize antes de llegar aquí-, es una restricción
 * adicional por id de programa dentro del propio servicio.
 */
@Component("accesoPrograma")
public class AccesoProgramaService {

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

    // --- Helpers que leen el SecurityContext directamente, para usar desde
    // dentro de un service (que no recibe Authentication como parámetro) ---

    public void verificarAcceso(Long idPrograma) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!permitido(idPrograma, authentication)) {
            throw new AccessDeniedException("No tienes acceso a este programa");
        }
    }

    public <T> List<T> filtrarPorAsignacion(List<T> items, ToLongFunction<T> idPrograma) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!esEvaluadorRestringido(authentication)) {
            return items;
        }
        Set<Long> asignados = programasAsignados(authentication);
        return items.stream().filter(item -> asignados.contains(idPrograma.applyAsLong(item))).toList();
    }
}
