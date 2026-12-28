package org.certificaciones.funproeibbackend.infrastructure.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("AccesoProgramaService - restricción de un evaluador a sus programas asignados")
class AccesoProgramaServiceTest {

    private final AccesoProgramaService service = new AccesoProgramaService();

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarComo(String rol, Set<Long> programasAsignados) {
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + rol));
        var auth = new UsernamePasswordAuthenticationToken("1", null, authorities);
        auth.setDetails(programasAsignados);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("sin autenticación en el contexto, no restringe")
    void permitido_sinAutenticacion_true() {
        assertThat(service.permitido(5L, null)).isTrue();
    }

    @Test
    @DisplayName("ADMIN siempre tiene acceso, sin importar sus programas asignados")
    void permitido_admin_siempreTrue() {
        autenticarComo("ADMIN", Set.of(1L));
        assertThat(service.permitido(99L, SecurityContextHolder.getContext().getAuthentication())).isTrue();
    }

    @Test
    @DisplayName("evaluador sin programas asignados (conjunto vacío) no está restringido")
    void permitido_evaluadorSinAsignacion_true() {
        autenticarComo("EVALUADOR", Set.of());
        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(service.permitido(1L, auth)).isTrue();
        assertThat(service.permitido(99L, auth)).isTrue();
        assertThat(service.esEvaluadorRestringido(auth)).isFalse();
    }

    @Test
    @DisplayName("evaluador con programas asignados solo accede a esos ids")
    void permitido_evaluadorConAsignacion_soloSusProgramas() {
        autenticarComo("EVALUADOR", Set.of(3L, 7L));
        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(service.permitido(3L, auth)).isTrue();
        assertThat(service.permitido(7L, auth)).isTrue();
        assertThat(service.permitido(5L, auth)).isFalse();
        assertThat(service.esEvaluadorRestringido(auth)).isTrue();
    }

    @Test
    @DisplayName("verificarAcceso lanza AccessDeniedException si el programa no está asignado")
    void verificarAcceso_noAsignado_lanzaExcepcion() {
        autenticarComo("EVALUADOR", Set.of(3L));
        assertThatThrownBy(() -> service.verificarAcceso(5L)).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }

    @Test
    @DisplayName("verificarAcceso no lanza nada si el programa sí está asignado")
    void verificarAcceso_asignado_noLanzaNada() {
        autenticarComo("EVALUADOR", Set.of(3L));
        service.verificarAcceso(3L);
    }

    @Test
    @DisplayName("filtrarPorAsignacion devuelve la lista completa si no hay restricción")
    void filtrarPorAsignacion_sinRestriccion_devuelveTodo() {
        autenticarComo("ADMIN", Set.of());
        List<Long> items = List.of(1L, 2L, 3L);
        assertThat(service.filtrarPorAsignacion(items, Long::longValue)).containsExactly(1L, 2L, 3L);
    }

    @Test
    @DisplayName("filtrarPorAsignacion recorta la lista a los ids asignados")
    void filtrarPorAsignacion_conRestriccion_recorta() {
        autenticarComo("EVALUADOR", Set.of(1L, 3L));
        List<Long> items = List.of(1L, 2L, 3L);
        assertThat(service.filtrarPorAsignacion(items, Long::longValue)).containsExactly(1L, 3L);
    }
}
