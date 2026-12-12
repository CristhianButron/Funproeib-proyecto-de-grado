package org.certificaciones.funproeibbackend.infrastructure.security;

import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JwtService - permisos en el token")
class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("clave-de-prueba-bien-larga-para-firmar-el-jwt-1234567890", 480);
    }

    @Test
    @DisplayName("Un token con permisos devuelve exactamente esos permisos al validar")
    void generarYValidar_conPermisos_devuelveLosMismosPermisos() {
        Set<Permiso> permisos = EnumSet.of(Permiso.POSTULANTES_VER, Permiso.PROGRAMAS_EDITAR);
        String token = jwtService.generarToken(10L, RolUsuario.EVALUADOR, permisos, Set.of());

        JwtService.DatosToken datos = jwtService.validar(token).orElseThrow();

        assertThat(datos.idUsuario()).isEqualTo(10L);
        assertThat(datos.rol()).isEqualTo(RolUsuario.EVALUADOR);
        assertThat(datos.permisos()).containsExactlyInAnyOrder(Permiso.POSTULANTES_VER, Permiso.PROGRAMAS_EDITAR);
    }

    @Test
    @DisplayName("Un token sin permisos (ADMIN/POSTULANTE) devuelve un conjunto vacío al validar")
    void generarYValidar_sinPermisos_devuelveConjuntoVacio() {
        String token = jwtService.generarToken(1L, RolUsuario.ADMIN, Set.of(), Set.of());

        JwtService.DatosToken datos = jwtService.validar(token).orElseThrow();

        assertThat(datos.permisos()).isEmpty();
    }

    @Test
    @DisplayName("Un token con programas asignados devuelve exactamente esos ids al validar")
    void generarYValidar_conProgramasAsignados_devuelveLosMismosIds() {
        String token = jwtService.generarToken(10L, RolUsuario.EVALUADOR, Set.of(), Set.of(3L, 7L));

        JwtService.DatosToken datos = jwtService.validar(token).orElseThrow();

        assertThat(datos.programasAsignados()).containsExactlyInAnyOrder(3L, 7L);
    }

    @Test
    @DisplayName("Un token sin programas asignados devuelve un conjunto vacío al validar")
    void generarYValidar_sinProgramasAsignados_devuelveConjuntoVacio() {
        String token = jwtService.generarToken(1L, RolUsuario.ADMIN, Set.of(), Set.of());

        JwtService.DatosToken datos = jwtService.validar(token).orElseThrow();

        assertThat(datos.programasAsignados()).isEmpty();
    }

    @Test
    @DisplayName("Un token inválido no se valida")
    void validar_tokenInvalido_devuelveVacio() {
        assertThat(jwtService.validar("esto-no-es-un-jwt")).isEmpty();
    }
}
