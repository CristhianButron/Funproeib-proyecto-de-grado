package org.certificaciones.funproeibbackend.security;

import org.certificaciones.funproeibbackend.model.enums.Permiso;
import org.certificaciones.funproeibbackend.model.enums.RolUsuario;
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
        String token = jwtService.generarToken(10L, RolUsuario.EVALUADOR, permisos);

        JwtService.DatosToken datos = jwtService.validar(token).orElseThrow();

        assertThat(datos.idUsuario()).isEqualTo(10L);
        assertThat(datos.rol()).isEqualTo(RolUsuario.EVALUADOR);
        assertThat(datos.permisos()).containsExactlyInAnyOrder(Permiso.POSTULANTES_VER, Permiso.PROGRAMAS_EDITAR);
    }

    @Test
    @DisplayName("Un token sin permisos (ADMIN/POSTULANTE) devuelve un conjunto vacío al validar")
    void generarYValidar_sinPermisos_devuelveConjuntoVacio() {
        String token = jwtService.generarToken(1L, RolUsuario.ADMIN, Set.of());

        JwtService.DatosToken datos = jwtService.validar(token).orElseThrow();

        assertThat(datos.permisos()).isEmpty();
    }

    @Test
    @DisplayName("Un token inválido no se valida")
    void validar_tokenInvalido_devuelveVacio() {
        assertThat(jwtService.validar("esto-no-es-un-jwt")).isEmpty();
    }
}
